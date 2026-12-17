package com.interviewcoach.domain.executive.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.company.domain.CompanyResearch;
import com.interviewcoach.domain.company.domain.CompanyResearchRepository;
import com.interviewcoach.domain.company.domain.CompanyResearchStatus;
import com.interviewcoach.domain.executive.domain.ExecutiveAnswer;
import com.interviewcoach.domain.executive.domain.ExecutiveAnswerRepository;
import com.interviewcoach.domain.executive.domain.ExecutiveInterview;
import com.interviewcoach.domain.executive.domain.ExecutiveInterviewRepository;
import com.interviewcoach.domain.executive.domain.ExecutiveInterviewStatus;
import com.interviewcoach.domain.executive.domain.ExecutiveTurn;
import com.interviewcoach.domain.executive.domain.ExecutiveTurnRepository;
import com.interviewcoach.domain.executive.domain.TurnKind;
import com.interviewcoach.domain.executive.dto.EvaluationResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewListItemResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveInterviewResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveReportResponse;
import com.interviewcoach.domain.executive.dto.ExecutiveTurnResponse;
import com.interviewcoach.domain.executive.dto.StartExecutiveInterviewRequest;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationInput;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExampleCheckOutput;
import com.interviewcoach.domain.executive.infrastructure.FinalReportInput;
import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;
import com.interviewcoach.domain.executive.infrastructure.InterviewContext;
import com.interviewcoach.domain.executive.infrastructure.TranscriptEntry;
import com.interviewcoach.domain.executive.knowledge.CompanyProfile;
import com.interviewcoach.domain.executive.knowledge.EvaluationArea;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import com.interviewcoach.domain.executive.knowledge.KnowledgeQuestion;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import com.interviewcoach.global.privacy.PersonalInfoMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 임원 면접의 DB 작업만 모은 컴포넌트 (AI 호출은 서비스가 트랜잭션 밖에서 한다: AiFeedbackTransactions 와 같은 이유).
 *
 * <p>진행 규칙은 여기서 서버가 강제한다: 지금 질문에만 답할 수 있음, 다시 답하기 횟수, 평가 중 중복 요청 차단(busyUntil),
 * 꼬리 질문의 필요성(TopicLedger), 면접 종료 조건(평가 지도).
 *
 * <p>질문 개수에는 정해진 한도가 없다. 면접관(AI)이 답변마다 평가 지도(assessment)를 고쳐 쓰고,
 * 판단 근거가 충분하다(readyToConclude)고 할 때 마무리 질문을 거쳐 끝낸다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutiveInterviewTransactions {

    private static final int MAX_COMPANY_CONTEXT_LENGTH = 4000;
    private static final int TRANSCRIPT_ANSWER_LIMIT = 1200;
    private static final int DAILY_START_LIMIT = 5;
    /** 면접을 끝내도 된다고 할 때 아직 근거가 하나도 없는(NOT_YET) 평가 영역이 이보다 많으면 받아들이지 않는다 */
    static final int MAX_UNASSESSED_AREAS_AT_END = 2;
    /** 오작동 안전장치: 질문이 이만큼 쌓이면 면접관 판단과 상관없이 끝낸다 (정상 면접은 닿지 않는 수) */
    static final int RUNAWAY_TURN_GUARD = 40;
    /** 판정에 쓰는 표시: 면접관이 평가를 마치기 전에 끝냄 */
    static final String NOT_CONCLUDED_REASON = "면접관이 평가 근거가 충분하다고 판단하기 전에 면접이 끝났습니다.";

    private final ExecutiveInterviewRepository interviewRepository;
    private final ExecutiveTurnRepository turnRepository;
    private final ExecutiveAnswerRepository answerRepository;
    private final CompanyResearchRepository companyResearchRepository;
    private final ExecutiveKnowledgeBase knowledgeBase;
    private final ExecutiveQuestionPlanner questionPlanner;
    private final ExecutiveScoreCalculator scoreCalculator;
    private final ObjectMapper objectMapper;
    private final Clock applicationClock;

    // ───────────────────────── 시작 ─────────────────────────

    /** 면접을 만들고 첫 질문(자기소개)을 낸다. 첫 질문은 AI 를 부르지 않는다 */
    @Transactional
    public ExecutiveInterviewResponse start(Long memberId, StartExecutiveInterviewRequest request) {
        LocalDateTime startOfToday = LocalDate.now(applicationClock).atStartOfDay();
        if (interviewRepository.countByMemberIdAndCreatedAtGreaterThanEqual(memberId, startOfToday) >= DAILY_START_LIMIT) {
            throw new BusinessException(ErrorCode.EXECUTIVE_DAILY_LIMIT_EXCEEDED);
        }
        String companyName = request.companyName().strip();
        String companyContext = buildCompanyContext(memberId, companyName, request.companyResearchId());
        ExecutiveInterview interview = interviewRepository.save(ExecutiveInterview.start(memberId, companyName,
                blankToNull(request.positionName()), maskOrNull(request.background()), companyContext,
                request.feedbackModeOrDefault(), request.pressureLevelOrDefault(), ExecutiveInterview.ADAPTIVE,
                weakestCompetencies(memberId)));

        KnowledgeQuestion opener = knowledgeBase.opener();
        turnRepository.save(ExecutiveTurn.main(interview.getId(), 1, opener.id(), opener.type(), opener.question(), opener.intent(), opener.competencies()));
        return buildResponse(interview);
    }

    // ───────────────────────── 답변 ─────────────────────────

    /** 답변을 평가할 준비: 규칙을 확인하고 면접을 잠근 뒤 AI 에 보낼 입력을 만든다 */
    @Transactional
    public EvaluationJob claimAnswer(Long memberId, Long interviewId, Long turnId, String maskedAnswer, boolean spoken) {
        ExecutiveInterview interview = lockOwnedInProgress(memberId, interviewId);
        List<ExecutiveTurn> turns = turnRepository.findByInterviewIdOrderBySequenceNoAsc(interviewId);
        ExecutiveTurn currentTurn = turns.get(turns.size() - 1);
        if (!currentTurn.getId().equals(turnId)) {
            throw new BusinessException(ErrorCode.EXECUTIVE_TURN_NOT_CURRENT);
        }
        List<ExecutiveAnswer> previousAnswers = answerRepository.findByTurnIdOrderByAttemptNoAsc(turnId);
        if (previousAnswers.size() >= interview.maxAttemptsPerTurn()) {
            throw new BusinessException(ErrorCode.EXECUTIVE_RETRY_LIMIT);
        }
        if (!interview.tryMarkBusy(LocalDateTime.now(applicationClock))) {
            throw new BusinessException(ErrorCode.EXECUTIVE_BUSY);
        }

        Map<Long, List<ExecutiveAnswer>> answersByTurn = answersByTurn(turns);
        List<TranscriptEntry> transcript = turns.subList(0, turns.size() - 1).stream()
                .map(turn -> {
                    Optional<ExecutiveAnswer> latest = latest(answersByTurn.get(turn.getId()));
                    return new TranscriptEntry(turn.getSequenceNo(), turn.getKind().name(), turn.getQuestionText(),
                            latest.map(answer -> truncate(answer.getAnswerText(), TRANSCRIPT_ANSWER_LIMIT)).orElse(null),
                            latest.map(ExecutiveAnswer::getScore).orElse(null));
                })
                .toList();
        List<AnswerEvaluationInput.PreviousAttempt> previousAttempts = previousAnswers.stream()
                .map(answer -> {
                    AnswerEvaluationOutput evaluation = readEvaluation(answer);
                    return new AnswerEvaluationInput.PreviousAttempt(answer.getAttemptNo(), answer.getAnswerText(),
                            answer.getScore() == null ? 0 : answer.getScore(),
                            evaluation == null || evaluation.improvements() == null ? List.of() : evaluation.improvements());
                })
                .toList();

        AnswerEvaluationOutput.InterviewAssessment previousAssessment = latestAssessmentBefore(turns, answersByTurn, currentTurn);
        AnswerEvaluationInput input = new AnswerEvaluationInput(
                interviewContext(interview), transcript, currentTurn.getSequenceNo(), currentTurn.getKind().name(),
                currentTurn.getQuestionText(), currentTurn.getIntent(), currentTurn.getCompetencies(), maskedAnswer,
                previousAnswers.size() + 1, previousAttempts,
                topicContext(TopicLedger.of(turns, answersByTurn, currentTurn, false, this::readEvaluation)),
                previousAssessment, earlierTopicFindings(turns, answersByTurn, currentTurn),
                isClosing(currentTurn), (int) turns.stream().filter(turn -> !answersByTurn.getOrDefault(turn.getId(), List.of()).isEmpty()).count(),
                questionPlanner.candidates(interview, turns, gapAreas(previousAssessment)), spoken,
                questionGuide(currentTurn), establishedRubric(previousAnswers), previousExample(previousAnswers, maskedAnswer));
        return new EvaluationJob(interviewId, turnId, previousAnswers.size() + 1, input);
    }

    /** 질문 DB 에 있는 본 질문이면 그 질문의 기대 요소·신호 (채점 기준표의 바탕) */
    private AnswerEvaluationInput.QuestionGuide questionGuide(ExecutiveTurn turn) {
        if (turn.getKind() != TurnKind.MAIN || turn.getQuestionCode() == null) {
            return null;
        }
        return knowledgeBase.question(turn.getQuestionCode())
                .map(question -> new AnswerEvaluationInput.QuestionGuide(question.expectedElements(), question.goodSignals(), question.redFlags()))
                .orElse(null);
    }

    /** 같은 질문에 처음 답했을 때 정한 기준표. 다시 답해도 기준을 바꾸지 않게 */
    private AnswerEvaluationOutput.Rubric establishedRubric(List<ExecutiveAnswer> previousAnswers) {
        return previousAnswers.stream().map(this::readEvaluation)
                .filter(evaluation -> evaluation != null && evaluation.rubric() != null)
                .map(AnswerEvaluationOutput::rubric).findFirst().orElse(null);
    }

    /** 직전 답변 평가에서 보여 준 추천 답변과, 이번 답변이 그것을 그대로 쓴 것인지 */
    private AnswerEvaluationInput.RecommendedExample previousExample(List<ExecutiveAnswer> previousAnswers, String answerText) {
        if (previousAnswers.isEmpty()) {
            return null;
        }
        ExecutiveAnswer last = previousAnswers.get(previousAnswers.size() - 1);
        AnswerEvaluationOutput evaluation = readEvaluation(last);
        ExampleVerification verification = readExampleVerification(last);
        if (evaluation == null || evaluation.improvedAnswerExample() == null || evaluation.improvedAnswerExample().isBlank()
                || (verification != null && !verification.shown())) {
            return null; // 보여 주지 않은 추천 답변은 지원자가 쓸 수 없었다
        }
        return new AnswerEvaluationInput.RecommendedExample(evaluation.improvedAnswerExample(),
                evaluation.exampleCheck() == null ? null : evaluation.exampleCheck().expectedScore(),
                verification == null ? null : verification.score(),
                TextSimilarity.dice(answerText, evaluation.improvedAnswerExample()) >= TextSimilarity.SAME_ANSWER_THRESHOLD);
    }

    /** 평가 결과를 저장하고 잠금을 푼다 */
    @Transactional
    public ExecutiveInterviewResponse saveAnswer(EvaluationJob job, String maskedAnswer, AnswerEvaluationOutput output, ExampleCheckOutput exampleCheck) {
        ExecutiveInterview interview = interviewRepository.findByIdForUpdate(job.interviewId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND));
        ExampleVerification verification = ExampleVerification.decide(output, exampleCheck);
        if (verification != null && verification.mismatch() != null && Math.abs(verification.mismatch()) > ExampleVerification.NOTABLE_MISMATCH) {
            log.info("추천 답변 예상 점수와 검증 점수 차이 interview={} turn={}: 예상 {} / 검증 {}", job.interviewId(), job.turnId(),
                    output.exampleCheck() == null ? null : output.exampleCheck().expectedScore(), verification.score());
        }
        answerRepository.save(ExecutiveAnswer.evaluated(job.turnId(), job.attemptNo(), maskedAnswer, output.score(), writeEvaluation(output, verification)));
        interview.releaseBusy();
        return buildResponse(interview);
    }

    /** AI 호출이 실패했을 때 잠금만 푼다 (답변은 저장하지 않으므로 같은 답을 다시 보낼 수 있다) */
    @Transactional
    public void release(Long interviewId) {
        interviewRepository.findByIdForUpdate(interviewId).ifPresent(ExecutiveInterview::releaseBusy);
    }

    // ───────────────────────── 다음 질문 ─────────────────────────

    /** 마지막 답변의 제안을 서버 규칙으로 걸러 다음 질문을 만든다. 더 물을 것이 없으면 그대로 (readyToFinish) */
    @Transactional
    public ExecutiveInterviewResponse proceed(Long memberId, Long interviewId) {
        ExecutiveInterview interview = lockOwnedInProgress(memberId, interviewId);
        if (interview.getBusyUntil() != null && interview.getBusyUntil().isAfter(LocalDateTime.now(applicationClock))) {
            throw new BusinessException(ErrorCode.EXECUTIVE_BUSY);
        }
        List<ExecutiveTurn> turns = turnRepository.findByInterviewIdOrderBySequenceNoAsc(interviewId);
        ExecutiveTurn currentTurn = turns.get(turns.size() - 1);
        Optional<ExecutiveAnswer> latestAnswer = latest(answerRepository.findByTurnIdOrderByAttemptNoAsc(currentTurn.getId()));
        if (latestAnswer.isEmpty()) {
            throw new BusinessException(ErrorCode.EXECUTIVE_ANSWER_REQUIRED);
        }
        AnswerEvaluationOutput latestEvaluation = readEvaluation(latestAnswer.get());
        AnswerEvaluationOutput.NextStep proposal = latestEvaluation == null ? null : latestEvaluation.next();
        Map<Long, List<ExecutiveAnswer>> answersByTurn = answersByTurn(turns);
        NextAction action = decideNextAction(interview, turns, answersByTurn, currentTurn, latestEvaluation);
        int nextSequence = currentTurn.getSequenceNo() + 1;

        if (action == NextAction.FOLLOW_UP) {
            List<String> competencies = validCompetencies(proposal.competencies(), currentTurn.getCompetencies());
            String ruleId = knowledgeBase.isFollowUpRule(proposal.ruleId()) ? proposal.ruleId() : null;
            turnRepository.save(ExecutiveTurn.followUp(interviewId, nextSequence, currentTurn.mainTurnId(),
                    proposal.question().strip(), proposal.intent(), competencies, ruleId));
        } else if (action == NextAction.NEXT_MAIN) {
            Set<String> gaps = gapAreas(latestEvaluation == null ? null : latestEvaluation.assessment());
            Optional<KnowledgeQuestion> resolved = questionPlanner.resolveMainQuestion(proposal == null ? null : proposal.questionId(), interview, turns, gaps);
            if (resolved.isPresent()) {
                KnowledgeQuestion question = resolved.get();
                // AI 가 자기가 고른 후보를 회사·대화 맥락에 맞게 다듬었으면 그 문장을, 아니면 데이터베이스 문장을 쓴다
                boolean aiPhrasingUsable = proposal != null && question.id().equals(proposal.questionId())
                        && proposal.question() != null && !proposal.question().isBlank() && !TopicLedger.isHostile(proposal.question());
                String questionText = aiPhrasingUsable ? proposal.question().strip() : question.question();
                turnRepository.save(ExecutiveTurn.main(interviewId, nextSequence, question.id(), question.type(),
                        questionText, question.intent(), question.competencies()));
            }
        } else if (action == NextAction.CLOSING) {
            questionPlanner.closingQuestion(interview, turns).ifPresent(question -> turnRepository.save(ExecutiveTurn.main(interviewId, nextSequence,
                    question.id(), question.type(), question.question(), question.intent(), question.competencies())));
        }
        return buildResponse(interview);
    }

    // ───────────────────────── 종료 ─────────────────────────

    @Transactional
    public FinishJob claimFinish(Long memberId, Long interviewId) {
        ExecutiveInterview interview = lockOwnedInProgress(memberId, interviewId);
        List<ExecutiveTurn> turns = turnRepository.findByInterviewIdOrderBySequenceNoAsc(interviewId);
        Map<Long, List<ExecutiveAnswer>> answersByTurn = answersByTurn(turns);
        List<ExecutiveTurn> answeredTurns = turns.stream().filter(turn -> !answersByTurn.getOrDefault(turn.getId(), List.of()).isEmpty()).toList();
        if (answeredTurns.isEmpty()) {
            throw new BusinessException(ErrorCode.EXECUTIVE_NOTHING_TO_FINISH);
        }
        if (!interview.tryMarkBusy(LocalDateTime.now(applicationClock))) {
            throw new BusinessException(ErrorCode.EXECUTIVE_BUSY);
        }

        List<FinalReportInput.TurnSummary> turnSummaries = new ArrayList<>();
        for (ExecutiveTurn turn : answeredTurns) {
            List<ExecutiveAnswer> attempts = answersByTurn.get(turn.getId());
            ExecutiveAnswer first = attempts.get(0);
            ExecutiveAnswer last = attempts.get(attempts.size() - 1);
            AnswerEvaluationOutput firstEvaluation = readEvaluation(first);
            turnSummaries.add(new FinalReportInput.TurnSummary(turn.getSequenceNo(), turn.getKind().name(), turn.getQuestionText(), turn.getIntent(),
                    first.getAnswerText(), scoreOf(first), last.getAnswerText(), scoreOf(last), attempts.size(),
                    firstEvaluation == null || firstEvaluation.doubts() == null ? List.of() : firstEvaluation.doubts()));
        }

        // 주제(본 질문 + 꼬리 질문)마다 점수 단위를 만든다. 검증 장부가 없는 예전 평가는 질문마다
        Map<Long, List<ExecutiveTurn>> turnsByTopic = new LinkedHashMap<>();
        answeredTurns.forEach(turn -> turnsByTopic.computeIfAbsent(turn.mainTurnId(), id -> new ArrayList<>()).add(turn));
        List<ExecutiveScoreCalculator.TurnEvaluations> scoreUnits = new ArrayList<>();
        List<FinalReportInput.TopicSummary> topicSummaries = new ArrayList<>();
        for (List<ExecutiveTurn> topicTurns : turnsByTopic.values()) {
            scoreUnits.addAll(topicScoreUnits(topicTurns, answersByTurn));
            topicSummary(turns, answersByTurn, topicTurns).ifPresent(topicSummaries::add);
        }
        ExecutiveScoreCalculator.ScoreResult scoreResult = scoreCalculator.calculate(scoreUnits);

        int answeredMainQuestions = (int) answeredTurns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN).count();
        ExecutiveTurn lastAnswered = answeredTurns.get(answeredTurns.size() - 1);
        AnswerEvaluationOutput.InterviewAssessment finalAssessment = TopicLedger.latestEvaluation(answersByTurn.get(lastAnswered.getId()), this::readEvaluation)
                .map(AnswerEvaluationOutput::assessment).orElse(null);
        // 평가 지도가 있는 면접: 면접관이 끝내도 된다고 했거나 마무리 질문까지 왔으면 "평가를 마친" 면접
        Boolean concluded = finalAssessment == null ? null
                : canConclude(finalAssessment) || answeredTurns.stream().anyMatch(ExecutiveInterviewTransactions::isClosing);
        String verdict = ExecutiveScoreCalculator.verdictLabel(scoreResult.firstAttemptScore(), answeredMainQuestions, concluded);
        FinalReportInput input = new FinalReportInput(interviewContext(interview), turnSummaries,
                scoreResult.firstAttemptScore(), scoreResult.bestAttemptScore(), verdict,
                scoreResult.competencies().stream().map(result -> new FinalReportInput.CompetencyResult(result.code(), result.name(),
                        result.firstAttemptScore(), result.bestAttemptScore(), result.observedCount())).toList(),
                topicSummaries, finalAssessment, concluded);
        return new FinishJob(interviewId, scoreResult, input, answeredMainQuestions, concluded, finalAssessment);
    }

    /**
     * 주제 하나의 점수 단위.
     * 장부가 있으면 주제 전체를 듣고 내린 마지막 결론(topicAssessment) 하나로 센다:
     * 실전 = 각 질문 첫 답변 흐름의 결론, 연습 후 = 다시 답한 것 중 최고 답변의 결론과 실전 결론 중 역량별 높은 쪽.
     * 장부가 없으면 예전처럼 질문마다 하나씩.
     */
    private List<ExecutiveScoreCalculator.TurnEvaluations> topicScoreUnits(List<ExecutiveTurn> topicTurns, Map<Long, List<ExecutiveAnswer>> answersByTurn) {
        for (int index = topicTurns.size() - 1; index >= 0; index--) {
            List<ExecutiveAnswer> attempts = answersByTurn.get(topicTurns.get(index).getId());
            ExecutiveAnswer first = attempts.get(0);
            AnswerEvaluationOutput firstEvaluation = readEvaluation(first);
            List<AnswerEvaluationOutput.TopicCompetency> firstTopic = topicAssessmentOf(firstEvaluation);
            if (firstTopic.isEmpty()) {
                continue;
            }
            ExecutiveAnswer best = bestAttempt(attempts);
            List<AnswerEvaluationOutput.TopicCompetency> bestTopic = mergeHigher(firstTopic, topicAssessmentOf(readEvaluation(best)));
            return List.of(ExecutiveScoreCalculator.TurnEvaluations.ofTopic(firstTopic, scoreOf(first), bestTopic, Math.max(scoreOf(first), scoreOf(best))));
        }
        List<ExecutiveScoreCalculator.TurnEvaluations> units = new ArrayList<>();
        for (ExecutiveTurn turn : topicTurns) {
            List<ExecutiveAnswer> attempts = answersByTurn.get(turn.getId());
            AnswerEvaluationOutput firstEvaluation = readEvaluation(attempts.get(0));
            AnswerEvaluationOutput bestEvaluation = readEvaluation(bestAttempt(attempts));
            if (firstEvaluation != null && bestEvaluation != null) {
                units.add(ExecutiveScoreCalculator.TurnEvaluations.of(firstEvaluation, bestEvaluation));
            }
        }
        return units;
    }

    /** 종합 평가에 넘길 주제별 검증 기록: 첫 답 점수, 꼬리 질문 수, 풀린 의문, 끝내 남은 의문, 최종 결론 */
    private Optional<FinalReportInput.TopicSummary> topicSummary(List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn,
                                                                 List<ExecutiveTurn> topicTurns) {
        ExecutiveTurn lastTurn = topicTurns.get(topicTurns.size() - 1);
        TopicLedger ledger = TopicLedger.of(turns, answersByTurn, lastTurn, true, this::readEvaluation);
        if (ledger.latest() == null) {
            return Optional.empty();
        }
        ExecutiveTurn mainTurn = ledger.mainTurn();
        List<ExecutiveAnswer> mainAttempts = answersByTurn.getOrDefault(mainTurn.getId(), List.of());
        List<String> unresolved = ledger.latest().openIssues() == null ? List.of() : ledger.latest().openIssues().stream()
                .filter(issue -> issue != null && !"LOW".equals(issue.importance()))
                .map(issue -> issue.stage() + "/" + issue.importance() + " (" + ledger.timesAsked(issue.id()) + "번 물음): " + issue.description())
                .toList();
        return Optional.of(new FinalReportInput.TopicSummary(mainTurn.getSequenceNo(), mainTurn.getQuestionText(),
                mainAttempts.isEmpty() ? 0 : scoreOf(mainAttempts.get(0)), ledger.followUpsAsked(),
                ledger.resolved(), unresolved, ledger.latest().answerState(),
                ledger.latest().topicAssessment() == null ? List.of() : ledger.latest().topicAssessment()));
    }

    private static List<AnswerEvaluationOutput.TopicCompetency> topicAssessmentOf(AnswerEvaluationOutput evaluation) {
        return evaluation == null || evaluation.verification() == null || evaluation.verification().topicAssessment() == null
                ? List.of() : evaluation.verification().topicAssessment();
    }

    private static List<AnswerEvaluationOutput.TopicCompetency> mergeHigher(List<AnswerEvaluationOutput.TopicCompetency> base,
                                                                           List<AnswerEvaluationOutput.TopicCompetency> other) {
        Map<String, AnswerEvaluationOutput.TopicCompetency> merged = new LinkedHashMap<>();
        base.forEach(item -> merged.put(item.code(), item));
        other.forEach(item -> merged.merge(item.code(), item, (left, right) -> right.score() > left.score() ? right : left));
        return List.copyOf(merged.values());
    }

    private static ExecutiveAnswer bestAttempt(List<ExecutiveAnswer> attempts) {
        return attempts.stream().max(Comparator.comparingInt(ExecutiveInterviewTransactions::scoreOf)).orElse(attempts.get(0));
    }

    @Transactional
    public ExecutiveInterviewResponse saveFinish(FinishJob job, FinalReportOutput narrative, String narrativeUnavailableReason, String modelName) {
        ExecutiveInterview interview = interviewRepository.findByIdForUpdate(job.interviewId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND));
        StoredReport storedReport = new StoredReport(narrative, narrativeUnavailableReason, job.answeredMainQuestions(), job.concluded(), job.finalAssessment());
        interview.finish(job.scoreResult().firstAttemptScore(), job.scoreResult().bestAttemptScore(),
                writeJson(job.scoreResult().competencies()), writeJson(storedReport), modelName, LocalDateTime.now(applicationClock));
        return buildResponse(interview);
    }

    // ───────────────────────── 조회 ─────────────────────────

    @Transactional(readOnly = true)
    public ExecutiveInterviewResponse find(Long memberId, Long interviewId) {
        return buildResponse(findOwned(memberId, interviewId));
    }

    @Transactional(readOnly = true)
    public List<ExecutiveInterviewListItemResponse> list(Long memberId) {
        return interviewRepository.findTop30ByMemberIdOrderByCreatedAtDesc(memberId).stream()
                .map(interview -> new ExecutiveInterviewListItemResponse(interview.getId(), interview.getCompanyName(), interview.getPositionName(),
                        interview.getFeedbackMode().name(), interview.getPressureLevel(), interview.getStatus().name(),
                        interview.getFirstAttemptScore(), interview.getBestAttemptScore(),
                        interview.getFirstAttemptScore() == null ? null : verdict(interview, readJson(interview.getFinalReportJson(), new TypeReference<StoredReport>() { })),
                        interview.getCreatedAt(), interview.getFinishedAt()))
                .toList();
    }

    // ───────────────────────── 규칙 ─────────────────────────

    enum NextAction { FOLLOW_UP, NEXT_MAIN, CLOSING, END }

    /**
     * 방금 답변의 평가(AI 제안)를 서버 규칙으로 걸러 다음 행동을 정한다.
     *
     * <ul>
     *   <li>꼬리 질문: 검증 장부로 필요성을 확인한다 (충분히 답했거나, 영향이 적거나, 같은 의문을 두 번 물었으면 안 함)</li>
     *   <li>끝내기: 면접관이 평가 근거가 충분하다(readyToConclude)고 했고, 근거가 전혀 없는 영역이 거의 없을 때만.
     *       끝내기 전에 마무리 질문("마지막으로 하고 싶은 말")을 한 번 한다</li>
     *   <li>근거가 부족한데 끝내자고 하면 → 다음 본 질문. 낼 본 질문이 더 없으면 → 끝</li>
     *   <li>마무리 질문에 답했으면 → 끝</li>
     *   <li>안전장치: 질문이 RUNAWAY_TURN_GUARD 개 쌓이면 → 끝</li>
     * </ul>
     */
    NextAction decideNextAction(ExecutiveInterview interview, List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn,
                                ExecutiveTurn currentTurn, AnswerEvaluationOutput latestEvaluation) {
        AnswerEvaluationOutput.NextStep proposal = latestEvaluation == null ? null : latestEvaluation.next();
        AnswerEvaluationOutput.InterviewAssessment assessment = latestEvaluation == null ? null : latestEvaluation.assessment();
        if (assessment == null) {
            return legacyNextAction(interview, turns, currentTurn, proposal);
        }
        if (isClosing(currentTurn) || turns.size() >= RUNAWAY_TURN_GUARD) {
            return NextAction.END;
        }
        // 본 질문 주제가 너무 적으면(마무리 질문 제외 3개 미만) 판정을 못 내리므로 끝내지 않는다
        long answeredMainTopics = turns.stream()
                .filter(turn -> turn.getKind() == TurnKind.MAIN && !isClosing(turn) && !answersByTurn.getOrDefault(turn.getId(), List.of()).isEmpty())
                .count();
        boolean ready = canConclude(assessment) && answeredMainTopics >= ExecutiveScoreCalculator.MIN_MAIN_ANSWERS_FOR_VERDICT;
        String proposedAction = proposal == null || proposal.action() == null ? "NEXT_MAIN" : proposal.action().strip().toUpperCase();
        NextAction action = switch (proposedAction) {
            case "FOLLOW_UP" -> NextAction.FOLLOW_UP;
            case "END" -> NextAction.END;
            default -> NextAction.NEXT_MAIN;
        };
        if (action == NextAction.FOLLOW_UP) {
            String blocked = TopicLedger.of(turns, answersByTurn, currentTurn, true, this::readEvaluation).followUpBlockReason(interview, latestEvaluation);
            if (blocked != null) {
                log.debug("꼬리 질문 생략 interview={} turn={}: {}", interview.getId(), currentTurn.getSequenceNo(), blocked);
                action = ready ? NextAction.END : NextAction.NEXT_MAIN;
            }
        }
        if (action == NextAction.END && !ready) {
            action = NextAction.NEXT_MAIN; // 근거가 부족한데 끝내자고 하면 계속 묻는다
        }
        if (action == NextAction.NEXT_MAIN && questionPlanner.candidates(interview, turns, gapAreas(assessment)).isEmpty()) {
            action = NextAction.END; // 더 낼 본 질문이 없다
        }
        if (action == NextAction.END && questionPlanner.closingQuestion(interview, turns).isPresent()) {
            action = NextAction.CLOSING;
        }
        return action;
    }

    /** 면접관이 끝내도 된다고 했고, 근거가 전혀 없는 영역이 거의 없는가 */
    static boolean canConclude(AnswerEvaluationOutput.InterviewAssessment assessment) {
        if (assessment == null || !assessment.readyToConclude()) {
            return false;
        }
        long unassessed = assessment.areas() == null ? Long.MAX_VALUE
                : assessment.areas().stream().filter(area -> area != null && "NOT_YET".equalsIgnoreCase(String.valueOf(area.status()).strip())).count();
        return unassessed <= MAX_UNASSESSED_AREAS_AT_END;
    }

    /** 평가 지도(장부)가 없던 예전 평가: 본 질문 수·꼬리 질문 수를 정해 두던 규칙 그대로 */
    private NextAction legacyNextAction(ExecutiveInterview interview, List<ExecutiveTurn> turns, ExecutiveTurn currentTurn,
                                        AnswerEvaluationOutput.NextStep proposal) {
        String proposedAction = proposal == null || proposal.action() == null ? "NEXT_MAIN" : proposal.action().strip().toUpperCase();
        NextAction action = switch (proposedAction) {
            case "FOLLOW_UP" -> NextAction.FOLLOW_UP;
            case "END" -> NextAction.END;
            default -> NextAction.NEXT_MAIN;
        };
        Long mainTurnId = currentTurn.mainTurnId();
        long followUpsUsed = turns.stream().filter(turn -> turn.getKind() == TurnKind.FOLLOW_UP && mainTurnId.equals(turn.getParentTurnId())).count();
        if (action == NextAction.FOLLOW_UP && (followUpsUsed >= interview.legacyMaxFollowUpsPerMain() || proposal.question() == null || proposal.question().isBlank())) {
            action = NextAction.NEXT_MAIN;
        }
        long mainsAsked = turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN).count();
        boolean plannedCountReached = interview.getPlannedMainQuestions() > 0 && mainsAsked >= interview.getPlannedMainQuestions();
        if (action == NextAction.END && interview.getPlannedMainQuestions() > 0 && !plannedCountReached) {
            action = NextAction.NEXT_MAIN;
        }
        if (action == NextAction.NEXT_MAIN && (plannedCountReached || isClosing(currentTurn)
                || questionPlanner.candidates(interview, turns, Set.of()).isEmpty())) {
            action = NextAction.END;
        }
        return action;
    }

    /** 아직 근거가 부족한 평가 영역 (NOT_YET, PARTIAL). 지도가 없으면 빈 집합 */
    static Set<String> gapAreas(AnswerEvaluationOutput.InterviewAssessment assessment) {
        if (assessment == null || assessment.areas() == null) {
            return Set.of();
        }
        return assessment.areas().stream()
                .filter(area -> area != null && area.area() != null)
                .filter(area -> "NOT_YET".equalsIgnoreCase(String.valueOf(area.status()).strip()) || "PARTIAL".equalsIgnoreCase(String.valueOf(area.status()).strip()))
                .map(AnswerEvaluationOutput.AreaStatus::area)
                .collect(Collectors.toSet());
    }

    private static boolean isClosing(ExecutiveTurn turn) {
        return turn.getKind() == TurnKind.MAIN && ExecutiveKnowledgeBase.CLOSING_TYPE.equals(turn.getQuestionType());
    }

    /** currentTurn 앞까지 답한 것 중 가장 최근 평가 지도 */
    private AnswerEvaluationOutput.InterviewAssessment latestAssessmentBefore(List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn,
                                                                            ExecutiveTurn currentTurn) {
        AnswerEvaluationOutput.InterviewAssessment found = null;
        for (ExecutiveTurn turn : turns) {
            if (turn.getSequenceNo() >= currentTurn.getSequenceNo()) {
                break;
            }
            AnswerEvaluationOutput evaluation = TopicLedger.latestEvaluation(answersByTurn.get(turn.getId()), this::readEvaluation).orElse(null);
            if (evaluation != null && evaluation.assessment() != null) {
                found = evaluation.assessment();
            }
        }
        return found;
    }

    /** 이 주제의 검증 장부를 AI 입력 모양으로 */
    private AnswerEvaluationInput.TopicContext topicContext(TopicLedger ledger) {
        AnswerEvaluationOutput.Verification latest = ledger.latest();
        List<AnswerEvaluationInput.OpenIssue> openIssues = latest == null || latest.openIssues() == null ? List.of()
                : latest.openIssues().stream().filter(issue -> issue != null && issue.id() != null)
                .map(issue -> new AnswerEvaluationInput.OpenIssue(issue, ledger.timesAsked(issue.id()))).toList();
        return new AnswerEvaluationInput.TopicContext(ledger.mainTurn().getSequenceNo(), ledger.followUpsAsked(), ledger.currentTargetIssueId(),
                openIssues, ledger.resolved(), latest == null || latest.topicAssessment() == null ? List.of() : latest.topicAssessment());
    }

    /** 앞 주제들에서 끝내 확인되지 않았거나 앞뒤가 안 맞았던 점 (지금 답변을 교차 검증할 때 참고) */
    private List<String> earlierTopicFindings(List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn, ExecutiveTurn currentTurn) {
        List<String> findings = new ArrayList<>();
        for (TopicLedger ledger : topicLedgers(turns, answersByTurn)) {
            if (ledger.mainTurn().getId().equals(currentTurn.mainTurnId())) {
                continue;
            }
            int mainNo = ledger.mainTurn().getSequenceNo();
            ledger.resolved().stream().filter(issue -> "CONTRADICTED".equalsIgnoreCase(String.valueOf(issue.outcome()).strip()))
                    .forEach(issue -> findings.add("Q" + mainNo + " 주제에서 앞뒤가 맞지 않음: " + issue.note()));
            if (ledger.latest() != null && ledger.latest().openIssues() != null) {
                ledger.latest().openIssues().stream()
                        .filter(issue -> issue != null && !"LOW".equalsIgnoreCase(String.valueOf(issue.importance()).strip()))
                        .forEach(issue -> findings.add("Q" + mainNo + " 주제에서 확인 안 됨 (" + ledger.timesAsked(issue.id()) + "번 물음): " + issue.description()));
            }
        }
        return findings;
    }

    /** 답한 기록이 있는 주제마다 장부 하나 (주제의 마지막 턴까지) */
    private List<TopicLedger> topicLedgers(List<ExecutiveTurn> turns, Map<Long, List<ExecutiveAnswer>> answersByTurn) {
        Map<Long, ExecutiveTurn> lastAnsweredByTopic = new LinkedHashMap<>();
        for (ExecutiveTurn turn : turns) {
            if (!answersByTurn.getOrDefault(turn.getId(), List.of()).isEmpty()) {
                lastAnsweredByTopic.put(turn.mainTurnId(), turn);
            }
        }
        return lastAnsweredByTopic.values().stream()
                .map(last -> TopicLedger.of(turns, answersByTurn, last, true, this::readEvaluation))
                .toList();
    }

    // ───────────────────────── 화면 응답 ─────────────────────────

    private ExecutiveInterviewResponse buildResponse(ExecutiveInterview interview) {
        List<ExecutiveTurn> turns = turnRepository.findByInterviewIdOrderBySequenceNoAsc(interview.getId());
        Map<Long, List<ExecutiveAnswer>> answersByTurn = answersByTurn(turns);
        boolean reveal = interview.canRevealEvaluations();

        List<ExecutiveTurnResponse> turnResponses = turns.stream().map(turn -> {
            List<ExecutiveAnswer> attempts = answersByTurn.getOrDefault(turn.getId(), List.of());
            boolean turnRevealed = reveal && !attempts.isEmpty();
            List<ExecutiveTurnResponse.AttemptResponse> attemptResponses = attempts.stream()
                    .map(answer -> new ExecutiveTurnResponse.AttemptResponse(answer.getAttemptNo(), answer.getAnswerText(),
                            reveal ? answer.getScore() : null,
                            reveal ? Optional.ofNullable(readEvaluation(answer)).map(evaluation -> EvaluationResponse.from(evaluation, readExampleVerification(answer), knowledgeBase)).orElse(null) : null))
                    .toList();
            return new ExecutiveTurnResponse(turn.getId(), turn.getSequenceNo(), turn.getKind().name(), turn.getQuestionType(),
                    turn.getQuestionText(), turnRevealed ? turn.getIntent() : null, attemptResponses);
        }).toList();

        boolean inProgress = interview.getStatus() == ExecutiveInterviewStatus.IN_PROGRESS;
        ExecutiveTurn currentTurn = turns.isEmpty() ? null : turns.get(turns.size() - 1);
        List<ExecutiveAnswer> currentAttempts = currentTurn == null ? List.of() : answersByTurn.getOrDefault(currentTurn.getId(), List.of());
        boolean anyAnswered = answersByTurn.values().stream().anyMatch(list -> !list.isEmpty());
        boolean readyToFinish = false;
        if (inProgress && currentTurn != null && !currentAttempts.isEmpty()) {
            AnswerEvaluationOutput latestEvaluation = readEvaluation(currentAttempts.get(currentAttempts.size() - 1));
            readyToFinish = decideNextAction(interview, turns, answersByTurn, currentTurn, latestEvaluation) == NextAction.END;
        }
        // 평가 영역 중 근거가 생긴 영역 수 (화면 진행 표시: 질문 개수 대신)
        AnswerEvaluationOutput.InterviewAssessment latestAssessment = currentTurn == null ? null
                : latestAssessmentBefore(turns, answersByTurn, currentTurn);
        if (currentTurn != null && !currentAttempts.isEmpty()) {
            AnswerEvaluationOutput current = readEvaluation(currentAttempts.get(currentAttempts.size() - 1));
            if (current != null && current.assessment() != null) {
                latestAssessment = current.assessment();
            }
        }
        int areasTotal = knowledgeBase.evaluationAreas().size();
        int areasAssessed = latestAssessment == null || latestAssessment.areas() == null ? 0 : (int) latestAssessment.areas().stream()
                .filter(area -> area != null && knowledgeBase.isEvaluationArea(area.area()))
                .filter(area -> !"NOT_YET".equalsIgnoreCase(String.valueOf(area.status()).strip()))
                .map(AnswerEvaluationOutput.AreaStatus::area).distinct().count();

        return new ExecutiveInterviewResponse(interview.getId(), interview.getCompanyName(), interview.getPositionName(),
                interview.getFeedbackMode().name(), interview.getPressureLevel(), interview.getPlannedMainQuestions(),
                (int) turns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN).count(), interview.maxAttemptsPerTurn(),
                interview.getStatus().name(), interview.getFocusCompetencies(),
                interview.getCompanyContext() != null && !interview.getCompanyContext().isBlank(),
                turnResponses,
                inProgress && currentTurn != null && currentAttempts.isEmpty(),
                inProgress && !currentAttempts.isEmpty() && currentAttempts.size() < interview.maxAttemptsPerTurn(),
                inProgress && !currentAttempts.isEmpty() && !readyToFinish,
                readyToFinish,
                inProgress && anyAnswered,
                new ExecutiveInterviewResponse.EvaluationProgress(areasAssessed, areasTotal),
                interview.isFinished() ? report(interview) : null,
                interview.getCreatedAt(), interview.getFinishedAt());
    }

    private ExecutiveReportResponse report(ExecutiveInterview interview) {
        List<ExecutiveScoreCalculator.CompetencyResult> competencies = readJson(interview.getCompetencyScoresJson(), new TypeReference<>() { });
        StoredReport storedReport = readJson(interview.getFinalReportJson(), new TypeReference<>() { });
        return new ExecutiveReportResponse(
                interview.getFirstAttemptScore() == null ? 0 : interview.getFirstAttemptScore(),
                interview.getBestAttemptScore() == null ? 0 : interview.getBestAttemptScore(),
                verdict(interview, storedReport),
                competencies == null ? List.of() : competencies.stream()
                        .map(result -> new ExecutiveReportResponse.CompetencyResultResponse(result.code(), result.name(),
                                result.firstAttemptScore(), result.bestAttemptScore(), result.observedCount()))
                        .toList(),
                storedReport == null ? null : storedReport.narrative(),
                storedReport == null ? "종합 평가 글을 불러오지 못했습니다." : storedReport.narrativeUnavailableReason(),
                areaResults(storedReport == null ? null : storedReport.finalAssessment()),
                storedReport == null ? null : storedReport.concluded(),
                storedReport == null || storedReport.finalAssessment() == null ? null : storedReport.finalAssessment().conclusionReason());
    }

    private List<ExecutiveReportResponse.AreaResultResponse> areaResults(AnswerEvaluationOutput.InterviewAssessment assessment) {
        if (assessment == null || assessment.areas() == null) {
            return List.of();
        }
        return assessment.areas().stream()
                .filter(area -> area != null && knowledgeBase.isEvaluationArea(area.area()))
                .map(area -> new ExecutiveReportResponse.AreaResultResponse(area.area(),
                        knowledgeBase.evaluationArea(area.area()).map(EvaluationArea::name).orElse(area.area()),
                        area.status(), area.score(), area.basis()))
                .toList();
    }

    private static String verdict(ExecutiveInterview interview, StoredReport storedReport) {
        return ExecutiveScoreCalculator.verdictLabel(interview.getFirstAttemptScore() == null ? 0 : interview.getFirstAttemptScore(),
                storedReport == null ? null : storedReport.answeredMainQuestions(),
                storedReport == null ? null : storedReport.concluded());
    }

    /**
     * 종합 평가 저장 형식. 뒤의 필드들은 나중에 추가돼 예전 면접에는 없다(null).
     * @param concluded       면접관이 평가 근거가 충분하다고 판단한 뒤 끝났는지 (평가 지도가 없던 면접은 null)
     * @param finalAssessment 끝날 때의 평가 지도 (영역별 상태·점수·근거)
     */
    record StoredReport(FinalReportOutput narrative, String narrativeUnavailableReason, Integer answeredMainQuestions,
                        Boolean concluded, AnswerEvaluationOutput.InterviewAssessment finalAssessment) {
    }

    // ───────────────────────── 도우미 ─────────────────────────

    private ExecutiveInterview lockOwnedInProgress(Long memberId, Long interviewId) {
        ExecutiveInterview interview = interviewRepository.findByIdForUpdate(interviewId)
                .filter(found -> found.isOwnedBy(memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND)); // 남의 면접은 "없음"으로 (존재 여부도 숨김)
        if (interview.isFinished()) {
            throw new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_FINISHED);
        }
        return interview;
    }

    private ExecutiveInterview findOwned(Long memberId, Long interviewId) {
        return interviewRepository.findById(interviewId)
                .filter(found -> found.isOwnedBy(memberId))
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND));
    }

    private Map<Long, List<ExecutiveAnswer>> answersByTurn(List<ExecutiveTurn> turns) {
        if (turns.isEmpty()) {
            return new HashMap<>();
        }
        return answerRepository.findByTurnIdInOrderByTurnIdAscAttemptNoAsc(turns.stream().map(ExecutiveTurn::getId).toList()).stream()
                .collect(Collectors.groupingBy(ExecutiveAnswer::getTurnId, LinkedHashMap::new, Collectors.toList()));
    }

    private InterviewContext interviewContext(ExecutiveInterview interview) {
        return new InterviewContext(interview.getCompanyName(), interview.getPositionName(), interview.getBackgroundText(),
                interview.getCompanyContext(), interview.getPressureLevel(), interview.getFocusCompetencies());
    }

    /**
     * 면접에 쓸 회사 맥락. ① 내가 한 회사 분석 결과 ② 지식 베이스의 회사 프로필(공식 사실 / 후기 / 가설을 구분해 표시).
     * 둘 다 없으면 null → AI 는 회사 특유의 사실을 지어내지 않고 일반 임원 면접으로 진행한다.
     */
    private String buildCompanyContext(Long memberId, String companyName, Long companyResearchId) {
        StringBuilder context = new StringBuilder();
        if (companyResearchId != null) {
            CompanyResearch research = companyResearchRepository.findById(companyResearchId)
                    .filter(found -> found.isOwnedBy(memberId) && found.getStatus() == CompanyResearchStatus.DONE)
                    .orElseThrow(() -> new BusinessException(ErrorCode.COMPANY_RESEARCH_NOT_FOUND));
            context.append("[지원자가 앱에서 실행한 회사 분석 결과 요약]\n").append(summarizeResearch(research.getResultJson())).append('\n');
        }
        knowledgeBase.findCompanyProfile(companyName).ifPresent(profile -> context.append(describeProfile(profile)));
        String text = context.toString().strip();
        return text.isEmpty() ? null : truncate(text, MAX_COMPANY_CONTEXT_LENGTH);
    }

    private String summarizeResearch(String resultJson) {
        try {
            Map<String, Object> result = objectMapper.readValue(resultJson, new TypeReference<>() { });
            StringBuilder summary = new StringBuilder();
            for (String key : List.of("oneLineSummary", "products", "recentNews", "jobDuties", "requirements", "techStack", "interviewReviewSummary")) {
                Object value = result.get(key);
                if (value != null && !(value instanceof List<?> list && list.isEmpty()) && !value.toString().isBlank()) {
                    summary.append("- ").append(key).append(": ").append(truncate(objectMapper.writeValueAsString(value), 700)).append('\n');
                }
            }
            return summary.toString();
        } catch (JsonProcessingException | IllegalArgumentException parseFailure) {
            return "";
        }
    }

    private static String describeProfile(CompanyProfile profile) {
        StringBuilder text = new StringBuilder("[내장 회사 프로필: ").append(profile.company()).append(" — 공식 자료·후기·가설을 구분해 쓸 것]\n");
        // 공식 자료는 항목마다 확인 수준(공식 원문 / 검색 요약)이 달라 괄호로 같이 넘긴다
        appendFacts(text, "공식 자료 (항목별 확인 수준은 괄호 안)", profile.officialFacts(), true);
        appendFacts(text, "면접 후기 (개인 경험, 회사 공식 방식 아님)", profile.reportedInterviewFacts(), false);
        appendFacts(text, "가설 (공식 자료에서 추론한 꼬리 질문 아이디어. 회사가 밝힌 면접 기준이 아니므로 채점 기준·감점 사유로 쓰지 않는다)", profile.hypotheses(), false);
        return text.toString();
    }

    private static void appendFacts(StringBuilder text, String label, List<CompanyProfile.ProfileFact> facts, boolean withApplicability) {
        if (facts == null || facts.isEmpty()) {
            return;
        }
        text.append(label).append(":\n");
        facts.stream().limit(6).forEach(fact -> {
            text.append("- ").append(fact.fact());
            if (withApplicability && fact.applicability() != null && !fact.applicability().isBlank()) {
                text.append(" (").append(fact.applicability()).append(')');
            }
            text.append('\n');
        });
    }

    /** 최근 끝난 면접 3개에서 평균이 가장 낮았던 역량 2개 (70점 미만만) */
    private List<String> weakestCompetencies(Long memberId) {
        Map<String, int[]> sums = new HashMap<>();
        for (ExecutiveInterview past : interviewRepository.findTop3ByMemberIdAndStatusOrderByFinishedAtDesc(memberId, ExecutiveInterviewStatus.FINISHED)) {
            List<ExecutiveScoreCalculator.CompetencyResult> results = readJson(past.getCompetencyScoresJson(), new TypeReference<>() { });
            if (results == null) {
                continue;
            }
            for (ExecutiveScoreCalculator.CompetencyResult result : results) {
                if (result.firstAttemptScore() != null) {
                    int[] sum = sums.computeIfAbsent(result.code(), code -> new int[2]);
                    sum[0] += result.firstAttemptScore();
                    sum[1] += 1;
                }
            }
        }
        return sums.entrySet().stream()
                .map(entry -> Map.entry(entry.getKey(), entry.getValue()[0] / (double) entry.getValue()[1]))
                .filter(entry -> entry.getValue() < 70 && knowledgeBase.isCompetency(entry.getKey()))
                .sorted(Map.Entry.comparingByValue())
                .limit(2)
                .map(Map.Entry::getKey)
                .toList();
    }

    private static final Set<String> ANSWER_STATES = Set.of("SUFFICIENT", "PARTIAL_EVIDENCE", "ROLE_UNCLEAR", "CONTRADICTION", "UNVERIFIED_CLAIM", "REPEATEDLY_INSUFFICIENT");
    private static final Set<String> ISSUE_STAGES = Set.of("FACT", "ROLE", "DECISION", "RESULT", "RESPONSIBILITY", "REPRODUCIBILITY", "CONSISTENCY", "MOTIVATION");
    private static final Set<String> IMPORTANCES = Set.of("HIGH", "MEDIUM", "LOW");
    private static final Set<String> OUTCOMES = Set.of("VERIFIED", "PARTIAL", "ADMITTED", "CONTRADICTED");
    private static final Set<String> AREA_STATUSES = Set.of("VERIFIED", "PARTIAL", "NOT_YET", "UNVERIFIABLE");

    /** 평가 저장 형식: AI 평가 JSON 에 서버가 한 추천 답변 검증 결과(exampleVerification)를 붙인다 */
    private String writeEvaluation(AnswerEvaluationOutput output, ExampleVerification verification) {
        com.fasterxml.jackson.databind.node.ObjectNode node = objectMapper.valueToTree(output);
        if (verification != null) {
            node.set(ExampleVerification.JSON_FIELD, objectMapper.valueToTree(verification));
        }
        return writeJson(node);
    }

    ExampleVerification readExampleVerification(ExecutiveAnswer answer) {
        if (answer.getEvaluationJson() == null) {
            return null;
        }
        try {
            com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(answer.getEvaluationJson()).get(ExampleVerification.JSON_FIELD);
            return node == null || node.isNull() ? null : objectMapper.treeToValue(node, ExampleVerification.class);
        } catch (JsonProcessingException parseFailure) {
            return null;
        }
    }

    /**
     * AI 출력의 범위를 서버가 다시 맞춘다: 점수 0~100, 역량 점수 1~5, 모르는 역량·영역 코드 제거,
     * 장부의 상태·단계·중요도 값을 정해진 값으로 (모르는 값은 보수적인 쪽으로).
     */
    public AnswerEvaluationOutput sanitize(AnswerEvaluationOutput output) {
        List<AnswerEvaluationOutput.CompetencyScore> competencyScores = output.competencyScores() == null ? List.of() : output.competencyScores().stream()
                .filter(competencyScore -> competencyScore != null && knowledgeBase.isCompetency(competencyScore.code()))
                .map(competencyScore -> new AnswerEvaluationOutput.CompetencyScore(competencyScore.code(), competencyScore.evidence(),
                        Math.max(1, Math.min(5, competencyScore.score()))))
                .toList();
        AnswerEvaluationOutput.ExampleSelfCheck selfCheck = output.exampleCheck() == null ? null
                : new AnswerEvaluationOutput.ExampleSelfCheck(Math.max(0, Math.min(100, output.exampleCheck().expectedScore())),
                nullToEmpty(output.exampleCheck().factsUsed()), nullToEmpty(output.exampleCheck().missingInfoQuestions()), output.exampleCheck().reason());
        return new AnswerEvaluationOutput(sanitizeRubric(output.rubric()), Math.max(0, Math.min(100, output.score())), output.summary(), competencyScores,
                output.strengths(), output.improvements(), nullToEmpty(output.optionalImprovements()), output.doubts(), output.improvedDirection(),
                output.improvedAnswerExample() == null ? "" : output.improvedAnswerExample().strip(), selfCheck,
                output.comparisonWithPrevious(), output.questionIntentExplained(),
                sanitizeVerification(output.verification()), sanitizeAssessment(output.assessment()), output.next());
    }

    private static final Set<String> CRITERION_STATUSES = Set.of("MET", "PARTIAL", "MISSING", "UNVERIFIABLE");

    private static AnswerEvaluationOutput.Rubric sanitizeRubric(AnswerEvaluationOutput.Rubric rubric) {
        if (rubric == null) {
            return null;
        }
        return new AnswerEvaluationOutput.Rubric(rubric.questionFocus(), sanitizeCriteria(rubric.core()), sanitizeCriteria(rubric.supporting()),
                nullToEmpty(rubric.notNeeded()), nullToEmpty(rubric.verifyLater()));
    }

    static List<AnswerEvaluationOutput.Criterion> sanitizeCriteria(List<AnswerEvaluationOutput.Criterion> criteria) {
        return criteria == null ? List.of() : criteria.stream()
                .filter(criterion -> criterion != null && criterion.description() != null && !criterion.description().isBlank())
                .map(criterion -> new AnswerEvaluationOutput.Criterion(TopicLedger.normalizeId(criterion.id()), criterion.description(),
                        oneOf(criterion.status(), CRITERION_STATUSES, "UNVERIFIABLE"), criterion.evidence()))
                .toList();
    }

    private static <T> List<T> nullToEmpty(List<T> values) {
        return values == null ? List.of() : values.stream().filter(java.util.Objects::nonNull).toList();
    }

    private AnswerEvaluationOutput.Verification sanitizeVerification(AnswerEvaluationOutput.Verification verification) {
        if (verification == null) {
            return null;
        }
        List<AnswerEvaluationOutput.ResolvedIssue> resolved = verification.resolvedIssues() == null ? List.of() : verification.resolvedIssues().stream()
                .filter(issue -> issue != null && !TopicLedger.normalizeId(issue.id()).isEmpty())
                .map(issue -> new AnswerEvaluationOutput.ResolvedIssue(TopicLedger.normalizeId(issue.id()),
                        oneOf(issue.outcome(), OUTCOMES, "PARTIAL"), issue.note()))
                .toList();
        List<AnswerEvaluationOutput.Issue> open = verification.openIssues() == null ? List.of() : verification.openIssues().stream()
                .filter(issue -> issue != null && !TopicLedger.normalizeId(issue.id()).isEmpty())
                .map(issue -> new AnswerEvaluationOutput.Issue(TopicLedger.normalizeId(issue.id()), oneOf(issue.stage(), ISSUE_STAGES, "FACT"),
                        oneOf(issue.importance(), IMPORTANCES, "MEDIUM"), issue.description()))
                .limit(6)
                .toList();
        List<AnswerEvaluationOutput.TopicCompetency> topic = verification.topicAssessment() == null ? List.of() : verification.topicAssessment().stream()
                .filter(item -> item != null && knowledgeBase.isCompetency(item.code()))
                .map(item -> new AnswerEvaluationOutput.TopicCompetency(item.code(), item.basis(), Math.max(1, Math.min(5, item.score()))))
                .toList();
        return new AnswerEvaluationOutput.Verification(oneOf(verification.answerState(), ANSWER_STATES, "PARTIAL_EVIDENCE"),
                resolved, open, topic, verification.followUpNecessity());
    }

    private AnswerEvaluationOutput.InterviewAssessment sanitizeAssessment(AnswerEvaluationOutput.InterviewAssessment assessment) {
        if (assessment == null) {
            return null;
        }
        Map<String, AnswerEvaluationOutput.AreaStatus> byArea = new LinkedHashMap<>();
        if (assessment.areas() != null) {
            for (AnswerEvaluationOutput.AreaStatus area : assessment.areas()) {
                if (area == null || !knowledgeBase.isEvaluationArea(area.area())) {
                    continue;
                }
                String status = oneOf(area.status(), AREA_STATUSES, "NOT_YET");
                int score = "NOT_YET".equals(status) ? 0 : Math.max(1, Math.min(5, area.score()));
                byArea.putIfAbsent(area.area(), new AnswerEvaluationOutput.AreaStatus(area.area(), status, score, area.basis()));
            }
        }
        // 빠진 영역은 "아직 근거 없음"으로 채운다 (끝내기 판단이 빠진 영역을 놓치지 않게)
        List<AnswerEvaluationOutput.AreaStatus> areas = knowledgeBase.evaluationAreas().stream()
                .map(area -> byArea.getOrDefault(area.code(), new AnswerEvaluationOutput.AreaStatus(area.code(), "NOT_YET", 0, "")))
                .toList();
        return new AnswerEvaluationOutput.InterviewAssessment(areas, assessment.readyToConclude(), assessment.conclusionReason());
    }

    private static String oneOf(String value, Set<String> allowed, String fallback) {
        String normalized = value == null ? "" : value.strip().toUpperCase();
        return allowed.contains(normalized) ? normalized : fallback;
    }

    private List<String> validCompetencies(List<String> proposed, List<String> fallback) {
        List<String> valid = proposed == null ? List.of() : proposed.stream().filter(knowledgeBase::isCompetency).distinct().limit(3).toList();
        return valid.isEmpty() ? fallback : valid;
    }

    private AnswerEvaluationOutput readEvaluation(ExecutiveAnswer answer) {
        return readJson(answer.getEvaluationJson(), new TypeReference<>() { });
    }

    private <T> T readJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException parseFailure) {
            log.warn("임원 면접 저장 JSON 을 읽지 못했습니다: {}", parseFailure.getOriginalMessage());
            return null;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException writeFailure) {
            throw new IllegalStateException("임원 면접 결과를 저장하지 못했습니다", writeFailure);
        }
    }

    private static Optional<ExecutiveAnswer> latest(List<ExecutiveAnswer> answers) {
        return answers == null || answers.isEmpty() ? Optional.empty() : Optional.of(answers.get(answers.size() - 1));
    }

    private static int scoreOf(ExecutiveAnswer answer) {
        return answer.getScore() == null ? 0 : answer.getScore();
    }

    private static String maskOrNull(String text) {
        return text == null || text.isBlank() ? null : PersonalInfoMasker.mask(text.strip());
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private static String truncate(String text, int maxLength) {
        return text == null || text.length() <= maxLength ? text : text.substring(0, maxLength) + "…";
    }

    /** 답변 평가 작업 (트랜잭션 밖 AI 호출에 넘길 값) */
    public record EvaluationJob(Long interviewId, Long turnId, int attemptNo, AnswerEvaluationInput input) {
    }

    /** 종합 평가 작업 */
    public record FinishJob(Long interviewId, ExecutiveScoreCalculator.ScoreResult scoreResult, FinalReportInput input, int answeredMainQuestions,
                            Boolean concluded, AnswerEvaluationOutput.InterviewAssessment finalAssessment) {
    }
}
