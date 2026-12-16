package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.AnswerRecord;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.domain.InterviewSession;
import com.interviewcoach.domain.practice.domain.InterviewSessionItem;
import com.interviewcoach.domain.practice.domain.InterviewSessionRepository;
import com.interviewcoach.domain.practice.domain.KeywordGradingResult;
import com.interviewcoach.domain.practice.domain.QuestionProgress;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
import com.interviewcoach.domain.practice.dto.AnswerResultResponse;
import com.interviewcoach.domain.practice.dto.InterviewQuestionResponse;
import com.interviewcoach.domain.practice.dto.InterviewSessionResponse;
import com.interviewcoach.domain.practice.dto.SessionListItemResponse;
import com.interviewcoach.domain.practice.dto.SessionSummaryResponse;
import com.interviewcoach.domain.practice.dto.StartInterviewRequest;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionChoice;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 모의 면접 진행을 담당한다: 시작 → (질문 보기 → 답하기 → 결과 보기 → 다음) 반복 → 총평.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InterviewSessionService {

    private final InterviewSessionRepository interviewSessionRepository;
    private final QuestionRepository questionRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final QuestionPicker questionPicker;
    private final WrongAnswerNoteService wrongAnswerNoteService;
    private final KeywordAnswerGrader keywordAnswerGrader;
    private final Clock applicationClock;

    @Transactional
    public InterviewSessionResponse startInterview(Long memberId, StartInterviewRequest startRequest) {
        List<QuestionCategory> selectedCategories = startRequest.categories() == null || startRequest.categories().isEmpty()
                ? Arrays.asList(QuestionCategory.values())
                : startRequest.categories();
        LocalDateTime now = LocalDateTime.now(applicationClock);

        Set<Long> wrongQuestionIds = null;
        if (startRequest.isWrongOnly()) {
            wrongQuestionIds = wrongAnswerNoteService.findUnresolvedWrongQuestionIds(memberId);
            if (wrongQuestionIds.isEmpty()) {
                throw new BusinessException(ErrorCode.NO_WRONG_ANSWERS);
            }
        }

        List<InterviewSession.PlannedQuestion> plannedQuestions = questionPicker.pickQuestions(memberId, selectedCategories,
                startRequest.questionCount(), startRequest.difficultyRange(), wrongQuestionIds, now);
        if (plannedQuestions.isEmpty()) {
            throw new BusinessException(startRequest.isWrongOnly() ? ErrorCode.NO_WRONG_ANSWERS : ErrorCode.NO_QUESTIONS_AVAILABLE);
        }
        InterviewSession openedSession = interviewSessionRepository.save(InterviewSession.open(memberId, selectedCategories, plannedQuestions, now));
        return toSessionResponse(openedSession);
    }

    public InterviewSessionResponse getInterview(Long memberId, Long sessionId) {
        return toSessionResponse(findOwnedSession(memberId, sessionId));
    }

    /** 객관식 답변: 정답 확인 → 기록 저장 → 학습 단계 갱신(맞히면 다음부터 주관식) */
    @Transactional
    public AnswerResultResponse answerMultipleChoice(Long memberId, Long sessionId, int sequence, Long selectedChoiceId) {
        InterviewSession session = findOwnedSession(memberId, sessionId);
        InterviewSessionItem answeringItem = session.requireAnswerableItem(sequence);
        requireAnswerMode(answeringItem, AnswerMode.MULTIPLE_CHOICE);

        Question question = loadQuestionWithChoices(answeringItem.getQuestion().getId());
        QuestionChoice selectedChoice = question.findChoice(selectedChoiceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT));
        LocalDateTime now = LocalDateTime.now(applicationClock);

        AnswerRecord savedAnswer = answerRecordRepository.save(AnswerRecord.ofMultipleChoice(
                memberId, question, session.getId(), selectedChoice.getId(), selectedChoice.getContent(), selectedChoice.isCorrect(), now));
        answeringItem.linkAnswerRecord(savedAnswer.getId());

        QuestionProgress progress = findOrStartProgress(memberId, question, now);
        progress.recordMultipleChoiceResult(selectedChoice.isCorrect(), now);
        return toAnswerResult(savedAnswer, question, progress);
    }

    /** 주관식 답변: 키워드 채점 → 기록 저장 → 복습 일정 갱신. AI 첨삭은 사용자가 원할 때 따로 요청한다 */
    @Transactional
    public AnswerResultResponse answerSubjective(Long memberId, Long sessionId, int sequence, String answerText) {
        InterviewSession session = findOwnedSession(memberId, sessionId);
        InterviewSessionItem answeringItem = session.requireAnswerableItem(sequence);
        requireAnswerMode(answeringItem, AnswerMode.SUBJECTIVE);

        Question question = loadQuestionWithChoices(answeringItem.getQuestion().getId());
        LocalDateTime now = LocalDateTime.now(applicationClock);
        String trimmedAnswerText = answerText.strip();
        KeywordGradingResult gradingResult = keywordAnswerGrader.grade(trimmedAnswerText, question.getKeywordGroups());

        AnswerRecord savedAnswer = answerRecordRepository.save(
                AnswerRecord.ofSubjective(memberId, question, session.getId(), trimmedAnswerText, gradingResult, now));
        answeringItem.linkAnswerRecord(savedAnswer.getId());

        QuestionProgress progress = findOrStartProgress(memberId, question, now);
        progress.recordSubjectiveScore(gradingResult.score(), now);
        return toAnswerResult(savedAnswer, question, progress);
    }

    /**
     * 다음 질문으로. 답하지 않고 넘기면 "패스" 로 남는다 (모르는 질문에 대처하는 연습도 면접의 일부)
     * fromSequence: 화면이 보고 있던 질문 번호. 같은 요청이 두 번 오면(더블 탭, 네트워크 재시도) 두 번째는 무시해서 질문을 건너뛰지 않는다.
     */
    @Transactional
    public InterviewSessionResponse moveToNextQuestion(Long memberId, Long sessionId, Integer fromSequence) {
        InterviewSession session = findOwnedSession(memberId, sessionId);
        session.moveToNextQuestion(fromSequence, LocalDateTime.now(applicationClock));
        return toSessionResponse(session);
    }

    @Transactional
    public SessionSummaryResponse finishInterview(Long memberId, Long sessionId) {
        InterviewSession session = findOwnedSession(memberId, sessionId);
        if (session.getFinishedAt() == null) {
            session.finish(LocalDateTime.now(applicationClock));
        }
        return summarize(session);
    }

    public SessionSummaryResponse getSummary(Long memberId, Long sessionId) {
        return summarize(findOwnedSession(memberId, sessionId));
    }

    public List<SessionListItemResponse> findRecentInterviews(Long memberId) {
        return interviewSessionRepository.findAllByMemberIdOrderByStartedAtDesc(memberId, PageRequest.of(0, 20)).stream()
                .map(session -> new SessionListItemResponse(session.getId(), session.getStatus().name(), session.getStartedAt(),
                        session.getItems().size(), session.getCurrentSequence(),
                        session.getSelectedCategoryList().size() == QuestionCategory.values().length
                                ? "전체 분야"
                                : session.getSelectedCategoryList().stream().map(QuestionCategory::getDisplayName).collect(Collectors.joining(", "))))
                .toList();
    }

    // ───────────────────────── 내부 도우미 ─────────────────────────

    /** 다른 회원의 세션 id 를 넣어도 "없음" 으로 응답한다 (존재 여부도 알려 주지 않음) */
    private InterviewSession findOwnedSession(Long memberId, Long sessionId) {
        return interviewSessionRepository.findByIdAndMemberId(sessionId, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_NOT_FOUND));
    }

    private Question loadQuestionWithChoices(Long questionId) {
        return questionRepository.findWithChoicesById(questionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
    }

    private void requireAnswerMode(InterviewSessionItem sessionItem, AnswerMode expectedMode) {
        if (sessionItem.getAnswerMode() != expectedMode) {
            throw new BusinessException(ErrorCode.ANSWER_MODE_MISMATCH);
        }
    }

    private QuestionProgress findOrStartProgress(Long memberId, Question question, LocalDateTime now) {
        return questionProgressRepository.findByMemberIdAndQuestionId(memberId, question.getId())
                .orElseGet(() -> questionProgressRepository.save(QuestionProgress.start(memberId, question, now)));
    }

    private InterviewSessionResponse toSessionResponse(InterviewSession session) {
        boolean sessionInProgress = session.getFinishedAt() == null;
        InterviewQuestionResponse currentQuestion = null;
        AnswerResultResponse currentResult = null;

        if (sessionInProgress) {
            InterviewSessionItem currentItem = session.getCurrentItem();
            Question question = loadQuestionWithChoices(currentItem.getQuestion().getId());
            currentQuestion = toInterviewQuestion(currentItem, question);
            if (currentItem.isAnswered()) {
                AnswerRecord answeredRecord = answerRecordRepository.findById(currentItem.getAnswerRecordId()).orElseThrow();
                QuestionProgress progress = questionProgressRepository.findByMemberIdAndQuestionId(session.getMemberId(), question.getId()).orElseThrow();
                currentResult = toAnswerResult(answeredRecord, question, progress);
            }
        }
        return new InterviewSessionResponse(session.getId(), session.getStatus().name(), session.getItems().size(),
                session.getCurrentSequence(), currentQuestion, currentResult);
    }

    private InterviewQuestionResponse toInterviewQuestion(InterviewSessionItem sessionItem, Question question) {
        List<InterviewQuestionResponse.ChoiceOption> choiceOptions = List.of();
        if (sessionItem.getAnswerMode() == AnswerMode.MULTIPLE_CHOICE) {
            List<QuestionChoice> shuffledChoices = new ArrayList<>(question.getChoices());
            // 항목 id 를 씨앗으로 섞어서, 새로고침해도 보기 순서가 바뀌지 않게 한다 (정답 위치는 질문마다 다름)
            Collections.shuffle(shuffledChoices, new Random(sessionItem.getId()));
            choiceOptions = shuffledChoices.stream()
                    .map(choice -> new InterviewQuestionResponse.ChoiceOption(choice.getId(), choice.getContent()))
                    .toList();
        }
        return new InterviewQuestionResponse(sessionItem.getSequence(), sessionItem.getAnswerMode().name(), question.getId(),
                question.getCategory().name(), question.getCategory().getDisplayName(), question.getTopic(),
                question.getDifficulty(), question.getImportance(),
                question.getFrequencySources().size(), question.getImportanceBasis(), question.getInterviewerQuestion(), choiceOptions);
    }

    private AnswerResultResponse toAnswerResult(AnswerRecord answerRecord, Question question, QuestionProgress progress) {
        boolean multipleChoice = answerRecord.getAnswerMode() == AnswerMode.MULTIPLE_CHOICE;
        return new AnswerResultResponse(
                answerRecord.getId(),
                answerRecord.getAnswerMode().name(),
                answerRecord.getCorrect(),
                multipleChoice ? question.getCorrectChoice().getId() : null,
                multipleChoice ? question.getChoiceExplanation() : null,
                answerRecord.getKeywordScore(),
                answerRecord.getMatchedKeywords(),
                answerRecord.getMissingKeywords(),
                question.getModelAnswer(),
                question.getFollowUpQuestions(),
                progress.getCurrentMode().name(),
                progress.getNextReviewAt());
    }

    private SessionSummaryResponse summarize(InterviewSession session) {
        Map<Long, AnswerRecord> answerById = answerRecordRepository.findAllBySessionIdOrderByIdAsc(session.getId()).stream()
                .collect(Collectors.toMap(AnswerRecord::getId, Function.identity()));

        List<SessionSummaryResponse.ItemSummary> itemSummaries = session.getItems().stream()
                .map(sessionItem -> {
                    AnswerRecord answerRecord = sessionItem.getAnswerRecordId() == null ? null : answerById.get(sessionItem.getAnswerRecordId());
                    Question question = sessionItem.getQuestion();
                    return new SessionSummaryResponse.ItemSummary(sessionItem.getSequence(), question.getId(), question.getTopic(),
                            question.getCategory().getDisplayName(), sessionItem.getAnswerMode().name(),
                            answerRecord == null ? null : answerRecord.getId(),
                            answerRecord == null ? null : answerRecord.getCorrect(),
                            answerRecord == null ? null : answerRecord.getEffectiveScore(),
                            answerRecord == null && sessionItem.getSequence() < session.getCurrentSequence()
                                    || answerRecord == null && session.getFinishedAt() != null);
                })
                .toList();

        List<AnswerRecord> sessionAnswers = new ArrayList<>(answerById.values());
        int multipleChoiceCount = (int) sessionAnswers.stream().filter(answer -> !answer.isSubjective()).count();
        int multipleChoiceCorrectCount = (int) sessionAnswers.stream().filter(answer -> Boolean.TRUE.equals(answer.getCorrect())).count();
        List<Integer> subjectiveScores = sessionAnswers.stream().filter(AnswerRecord::isSubjective)
                .map(AnswerRecord::getEffectiveScore).filter(Objects::nonNull).toList();
        Integer subjectiveAverageScore = subjectiveScores.isEmpty()
                ? null
                : (int) Math.round(subjectiveScores.stream().mapToInt(Integer::intValue).average().orElse(0));

        return new SessionSummaryResponse(session.getId(), session.getStatus().name(), session.getStartedAt(), session.getFinishedAt(),
                session.getItems().size(), sessionAnswers.size(), multipleChoiceCorrectCount, multipleChoiceCount,
                subjectiveAverageScore, itemSummaries);
    }
}
