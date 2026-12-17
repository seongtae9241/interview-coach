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
import com.interviewcoach.domain.executive.infrastructure.FinalReportInput;
import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;
import com.interviewcoach.domain.executive.infrastructure.InterviewContext;
import com.interviewcoach.domain.executive.infrastructure.TranscriptEntry;
import com.interviewcoach.domain.executive.knowledge.CompanyProfile;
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
import java.util.stream.Collectors;

/**
 * 임원 면접의 DB 작업만 모은 컴포넌트 (AI 호출은 서비스가 트랜잭션 밖에서 한다: AiFeedbackTransactions 와 같은 이유).
 *
 * <p>진행 규칙은 여기서 서버가 강제한다: 지금 질문에만 답할 수 있음, 다시 답하기 횟수, 본 질문당 꼬리 질문 수,
 * 본 질문 총 개수, 평가 중 중복 요청 차단(busyUntil).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExecutiveInterviewTransactions {

    private static final int MAX_COMPANY_CONTEXT_LENGTH = 4000;
    private static final int TRANSCRIPT_ANSWER_LIMIT = 1200;
    private static final int DAILY_START_LIMIT = 5;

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
                request.feedbackModeOrDefault(), request.pressureLevelOrDefault(), request.mainQuestionsOrDefault(),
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

        AnswerEvaluationInput input = new AnswerEvaluationInput(
                interviewContext(interview), transcript, currentTurn.getSequenceNo(), currentTurn.getKind().name(),
                currentTurn.getQuestionText(), currentTurn.getIntent(), currentTurn.getCompetencies(), maskedAnswer,
                previousAnswers.size() + 1, previousAttempts,
                followUpsRemaining(interview, turns, currentTurn), questionPlanner.mainQuestionsRemaining(interview, turns),
                questionPlanner.candidates(interview, turns), spoken);
        return new EvaluationJob(interviewId, turnId, previousAnswers.size() + 1, input);
    }

    /** 평가 결과를 저장하고 잠금을 푼다 */
    @Transactional
    public ExecutiveInterviewResponse saveAnswer(EvaluationJob job, String maskedAnswer, AnswerEvaluationOutput rawOutput) {
        ExecutiveInterview interview = interviewRepository.findByIdForUpdate(job.interviewId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND));
        AnswerEvaluationOutput output = sanitize(rawOutput);
        answerRepository.save(ExecutiveAnswer.evaluated(job.turnId(), job.attemptNo(), maskedAnswer, output.score(), writeJson(output)));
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
        AnswerEvaluationOutput.NextStep proposal = Optional.ofNullable(readEvaluation(latestAnswer.get()))
                .map(AnswerEvaluationOutput::next).orElse(null);
        NextAction action = decideNextAction(interview, turns, currentTurn, proposal);
        int nextSequence = currentTurn.getSequenceNo() + 1;

        if (action == NextAction.FOLLOW_UP) {
            List<String> competencies = validCompetencies(proposal.competencies(), currentTurn.getCompetencies());
            String ruleId = knowledgeBase.isFollowUpRule(proposal.ruleId()) ? proposal.ruleId() : null;
            turnRepository.save(ExecutiveTurn.followUp(interviewId, nextSequence, currentTurn.mainTurnId(),
                    proposal.question().strip(), proposal.intent(), competencies, ruleId));
        } else if (action == NextAction.NEXT_MAIN) {
            Optional<KnowledgeQuestion> resolved = questionPlanner.resolveMainQuestion(proposal == null ? null : proposal.questionId(), interview, turns);
            if (resolved.isPresent()) {
                KnowledgeQuestion question = resolved.get();
                // AI 가 자기가 고른 후보를 회사·대화 맥락에 맞게 다듬었으면 그 문장을, 아니면 데이터베이스 문장을 쓴다
                boolean aiPhrasingUsable = proposal != null && question.id().equals(proposal.questionId())
                        && proposal.question() != null && !proposal.question().isBlank();
                String questionText = aiPhrasingUsable ? proposal.question().strip() : question.question();
                turnRepository.save(ExecutiveTurn.main(interviewId, nextSequence, question.id(), question.type(),
                        questionText, question.intent(), question.competencies()));
            }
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

        List<ExecutiveScoreCalculator.TurnEvaluations> turnEvaluations = new ArrayList<>();
        List<FinalReportInput.TurnSummary> turnSummaries = new ArrayList<>();
        for (ExecutiveTurn turn : answeredTurns) {
            List<ExecutiveAnswer> attempts = answersByTurn.get(turn.getId());
            ExecutiveAnswer first = attempts.get(0);
            ExecutiveAnswer best = attempts.stream().max(Comparator.comparingInt(answer -> answer.getScore() == null ? 0 : answer.getScore())).orElse(first);
            ExecutiveAnswer last = attempts.get(attempts.size() - 1);
            AnswerEvaluationOutput firstEvaluation = readEvaluation(first);
            turnEvaluations.add(new ExecutiveScoreCalculator.TurnEvaluations(firstEvaluation, readEvaluation(best)));
            turnSummaries.add(new FinalReportInput.TurnSummary(turn.getSequenceNo(), turn.getKind().name(), turn.getQuestionText(), turn.getIntent(),
                    first.getAnswerText(), scoreOf(first), last.getAnswerText(), scoreOf(last), attempts.size(),
                    firstEvaluation == null || firstEvaluation.doubts() == null ? List.of() : firstEvaluation.doubts()));
        }
        ExecutiveScoreCalculator.ScoreResult scoreResult = scoreCalculator.calculate(turnEvaluations.stream()
                .filter(turn -> turn.first() != null && turn.best() != null).toList());
        int answeredMainQuestions = (int) answeredTurns.stream().filter(turn -> turn.getKind() == TurnKind.MAIN).count();
        String verdict = ExecutiveScoreCalculator.verdictLabel(scoreResult.firstAttemptScore(), answeredMainQuestions);
        FinalReportInput input = new FinalReportInput(interviewContext(interview), turnSummaries,
                scoreResult.firstAttemptScore(), scoreResult.bestAttemptScore(), verdict,
                scoreResult.competencies().stream().map(result -> new FinalReportInput.CompetencyResult(result.code(), result.name(),
                        result.firstAttemptScore(), result.bestAttemptScore(), result.observedCount())).toList());
        return new FinishJob(interviewId, scoreResult, input, answeredMainQuestions);
    }

    @Transactional
    public ExecutiveInterviewResponse saveFinish(FinishJob job, FinalReportOutput narrative, String narrativeUnavailableReason, String modelName) {
        ExecutiveInterview interview = interviewRepository.findByIdForUpdate(job.interviewId())
                .orElseThrow(() -> new BusinessException(ErrorCode.EXECUTIVE_INTERVIEW_NOT_FOUND));
        StoredReport storedReport = new StoredReport(narrative, narrativeUnavailableReason, job.answeredMainQuestions());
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

    enum NextAction { FOLLOW_UP, NEXT_MAIN, END }

    /**
     * AI 제안을 서버 규칙으로 확정한다.
     * - 꼬리 질문 한도를 넘었거나 질문 문장이 없으면 → 다음 본 질문
     * - 본 질문을 다 했으면 → 종료
     * - AI 가 일찍 끝내자고 해도 정한 본 질문 수는 채운다
     */
    NextAction decideNextAction(ExecutiveInterview interview, List<ExecutiveTurn> turns, ExecutiveTurn currentTurn,
                                AnswerEvaluationOutput.NextStep proposal) {
        String proposedAction = proposal == null || proposal.action() == null ? "NEXT_MAIN" : proposal.action().strip().toUpperCase();
        NextAction action = switch (proposedAction) {
            case "FOLLOW_UP" -> NextAction.FOLLOW_UP;
            case "END" -> NextAction.END;
            default -> NextAction.NEXT_MAIN;
        };
        if (action == NextAction.FOLLOW_UP
                && (followUpsRemaining(interview, turns, currentTurn) <= 0 || proposal.question() == null || proposal.question().isBlank())) {
            action = NextAction.NEXT_MAIN;
        }
        int mainQuestionsRemaining = questionPlanner.mainQuestionsRemaining(interview, turns);
        if (action == NextAction.END && mainQuestionsRemaining > 0) {
            action = NextAction.NEXT_MAIN;
        }
        if (action == NextAction.NEXT_MAIN && (mainQuestionsRemaining <= 0 || questionPlanner.candidates(interview, turns).isEmpty())) {
            action = NextAction.END;
        }
        return action;
    }

    private int followUpsRemaining(ExecutiveInterview interview, List<ExecutiveTurn> turns, ExecutiveTurn currentTurn) {
        Long mainTurnId = currentTurn.mainTurnId();
        long followUpsUsed = turns.stream().filter(turn -> turn.getKind() == TurnKind.FOLLOW_UP && mainTurnId.equals(turn.getParentTurnId())).count();
        return (int) Math.max(0, interview.maxFollowUpsPerMain() - followUpsUsed);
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
                            reveal ? Optional.ofNullable(readEvaluation(answer)).map(evaluation -> EvaluationResponse.from(evaluation, knowledgeBase)).orElse(null) : null))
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
            AnswerEvaluationOutput.NextStep proposal = Optional.ofNullable(readEvaluation(currentAttempts.get(currentAttempts.size() - 1)))
                    .map(AnswerEvaluationOutput::next).orElse(null);
            readyToFinish = decideNextAction(interview, turns, currentTurn, proposal) == NextAction.END;
        }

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
                storedReport == null ? "종합 평가 글을 불러오지 못했습니다." : storedReport.narrativeUnavailableReason());
    }

    private static String verdict(ExecutiveInterview interview, StoredReport storedReport) {
        return ExecutiveScoreCalculator.verdictLabel(interview.getFirstAttemptScore() == null ? 0 : interview.getFirstAttemptScore(),
                storedReport == null ? null : storedReport.answeredMainQuestions());
    }

    /** 종합 평가 저장 형식. answeredMainQuestions 는 나중에 추가돼 예전 면접에는 없다(null) */
    record StoredReport(FinalReportOutput narrative, String narrativeUnavailableReason, Integer answeredMainQuestions) {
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
        appendFacts(text, "가설 (공식 가치에서 추론한 검증 포인트, 회사가 밝힌 면접 기준 아님)", profile.hypotheses(), false);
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

    /** AI 출력의 범위를 서버가 다시 맞춘다: 점수 0~100, 역량 점수 1~5, 모르는 역량 코드 제거 */
    private AnswerEvaluationOutput sanitize(AnswerEvaluationOutput output) {
        List<AnswerEvaluationOutput.CompetencyScore> competencyScores = output.competencyScores() == null ? List.of() : output.competencyScores().stream()
                .filter(competencyScore -> knowledgeBase.isCompetency(competencyScore.code()))
                .map(competencyScore -> new AnswerEvaluationOutput.CompetencyScore(competencyScore.code(), competencyScore.evidence(),
                        Math.max(1, Math.min(5, competencyScore.score()))))
                .toList();
        return new AnswerEvaluationOutput(Math.max(0, Math.min(100, output.score())), output.summary(), competencyScores,
                output.strengths(), output.improvements(), output.doubts(), output.improvedDirection(), output.improvedAnswerExample(),
                output.comparisonWithPrevious(), output.questionIntentExplained(), output.next());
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
    public record FinishJob(Long interviewId, ExecutiveScoreCalculator.ScoreResult scoreResult, FinalReportInput input, int answeredMainQuestions) {
    }
}
