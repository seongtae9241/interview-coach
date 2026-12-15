package com.interviewcoach.domain.report.application;

import com.interviewcoach.domain.feedback.domain.AiFeedback;
import com.interviewcoach.domain.feedback.domain.AiFeedbackRepository;
import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.AnswerRecord;
import com.interviewcoach.domain.practice.domain.AnswerRecordRepository;
import com.interviewcoach.domain.practice.domain.QuestionProgress;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse.CategoryStat;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse.MissedConcept;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse.RegretfulAnswer;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse.WeakQuestion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 지금까지의 답변을 모아 약점을 분석한다. (AI 없이 통계만으로 계산 → 언제나 즉시 볼 수 있다)
 *
 * <p>분야 등급 기준
 * <ul>
 *   <li>기록 부족: 그 분야 답변이 3개 미만</li>
 *   <li>보강 필요: 객관식 정답률 60% 미만 또는 주관식 평균 60점 미만</li>
 *   <li>양호: 객관식 80% 이상이고 주관식 평균 75점 이상(주관식 기록이 없으면 객관식만으로)</li>
 *   <li>그 외: 보통</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WeaknessReportService {

    private static final int MINIMUM_ANSWERS_FOR_LEVEL = 3;
    private static final int WEAK_SCORE_THRESHOLD = 60;
    private static final int REGRETFUL_ANSWER_LIMIT = 10;
    private static final int WEAK_QUESTION_LIMIT = 10;
    private static final int MISSED_CONCEPT_LIMIT = 15;
    private static final int PREVIEW_LENGTH = 120;

    private final QuestionRepository questionRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final AnswerRecordRepository answerRecordRepository;
    private final AiFeedbackRepository aiFeedbackRepository;
    private final Clock applicationClock;

    public WeaknessReportResponse buildReport(Long memberId) {
        Map<QuestionCategory, Long> totalQuestionsByCategory = questionRepository.countByCategory().stream()
                .collect(Collectors.toMap(QuestionRepository.CategoryQuestionCount::getCategory, QuestionRepository.CategoryQuestionCount::getQuestionCount));
        List<QuestionProgress> progresses = questionProgressRepository.findAllWithQuestionByMemberId(memberId);
        List<AnswerRecord> answers = answerRecordRepository.findAllWithQuestionByMemberId(memberId);
        Map<Long, AiFeedback> aiFeedbackByAnswerId = aiFeedbackRepository.findAllByMemberId(memberId).stream()
                .collect(Collectors.toMap(AiFeedback::getAnswerRecordId, Function.identity()));
        LocalDateTime now = LocalDateTime.now(applicationClock);

        List<CategoryStat> categoryStats = Arrays.stream(QuestionCategory.values())
                .filter(category -> totalQuestionsByCategory.getOrDefault(category, 0L) > 0)
                .map(category -> buildCategoryStat(category, totalQuestionsByCategory.get(category).intValue(), progresses, answers))
                .toList();

        return new WeaknessReportResponse(
                totalQuestionsByCategory.values().stream().mapToInt(Long::intValue).sum(),
                progresses.size(),
                (int) progresses.stream().filter(progress -> progress.getCurrentMode() == AnswerMode.SUBJECTIVE).count(),
                answers.size(),
                multipleChoiceAccuracy(answers),
                subjectiveAverage(answers),
                progresses.stream().filter(progress -> progress.isDueForReview(now)).count(),
                categoryStats,
                findWeakQuestions(progresses),
                countMissedConcepts(answers, aiFeedbackByAnswerId.values()),
                findRegretfulAnswers(answers, aiFeedbackByAnswerId));
    }

    private CategoryStat buildCategoryStat(QuestionCategory category, int totalQuestions, List<QuestionProgress> progresses, List<AnswerRecord> answers) {
        List<AnswerRecord> categoryAnswers = answers.stream().filter(answer -> answer.getQuestion().getCategory() == category).toList();
        int seenQuestions = (int) progresses.stream().filter(progress -> progress.getQuestion().getCategory() == category).count();
        int multipleChoiceAttempts = (int) categoryAnswers.stream().filter(answer -> !answer.isSubjective()).count();
        int subjectiveAttempts = (int) categoryAnswers.stream().filter(AnswerRecord::isSubjective).count();
        Integer accuracy = multipleChoiceAccuracy(categoryAnswers);
        Integer average = subjectiveAverage(categoryAnswers);
        return new CategoryStat(category.name(), category.getDisplayName(), category.getGroupName(), totalQuestions, seenQuestions,
                multipleChoiceAttempts, accuracy, subjectiveAttempts, average, decideLevel(categoryAnswers.size(), accuracy, average));
    }

    private String decideLevel(int answerCount, Integer multipleChoiceAccuracy, Integer subjectiveAverage) {
        if (answerCount < MINIMUM_ANSWERS_FOR_LEVEL) {
            return "기록 부족";
        }
        boolean weakChoice = multipleChoiceAccuracy != null && multipleChoiceAccuracy < 60;
        boolean weakSubjective = subjectiveAverage != null && subjectiveAverage < 60;
        if (weakChoice || weakSubjective) {
            return "보강 필요";
        }
        boolean goodChoice = multipleChoiceAccuracy == null || multipleChoiceAccuracy >= 80;
        boolean goodSubjective = subjectiveAverage == null || subjectiveAverage >= 75;
        return goodChoice && goodSubjective ? "양호" : "보통";
    }

    private Integer multipleChoiceAccuracy(List<AnswerRecord> answers) {
        List<AnswerRecord> choiceAnswers = answers.stream().filter(answer -> !answer.isSubjective()).toList();
        if (choiceAnswers.isEmpty()) {
            return null;
        }
        long correctCount = choiceAnswers.stream().filter(answer -> Boolean.TRUE.equals(answer.getCorrect())).count();
        return (int) Math.round(correctCount * 100.0 / choiceAnswers.size());
    }

    private Integer subjectiveAverage(List<AnswerRecord> answers) {
        List<Integer> scores = answers.stream().filter(AnswerRecord::isSubjective).map(AnswerRecord::getEffectiveScore).filter(Objects::nonNull).toList();
        return scores.isEmpty() ? null : (int) Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
    }

    /** 점수가 낮거나(주관식) 아직 객관식도 못 넘긴 채 여러 번 틀린 질문 */
    private List<WeakQuestion> findWeakQuestions(List<QuestionProgress> progresses) {
        return progresses.stream()
                .filter(progress -> (progress.getLatestScore() != null && progress.getLatestScore() < 70)
                        || (progress.getCurrentMode() == AnswerMode.MULTIPLE_CHOICE && progress.getAttemptCount() >= 1))
                .sorted(Comparator.comparing((QuestionProgress progress) -> progress.getLatestScore() == null ? -1 : progress.getLatestScore())
                        .thenComparing(QuestionProgress::getAttemptCount, Comparator.reverseOrder()))
                .limit(WEAK_QUESTION_LIMIT)
                .map(progress -> new WeakQuestion(progress.getQuestion().getId(), progress.getQuestion().getTopic(),
                        progress.getQuestion().getCategory().getDisplayName(), progress.getCurrentMode().name(),
                        progress.getLatestScore(), progress.getAttemptCount(), progress.getNextReviewAt()))
                .toList();
    }

    /** 키워드 채점에서 빠진 개념 + AI 가 지적한 빠진 개념을 합쳐 많이 빠뜨린 순으로 */
    private List<MissedConcept> countMissedConcepts(List<AnswerRecord> answers, java.util.Collection<AiFeedback> aiFeedbacks) {
        Map<String, Integer> missedCountByConcept = new HashMap<>();
        answers.stream().filter(AnswerRecord::isSubjective)
                .flatMap(answer -> answer.getMissingKeywords().stream())
                .forEach(concept -> missedCountByConcept.merge(concept, 1, Integer::sum));
        aiFeedbacks.stream()
                .flatMap(aiFeedback -> aiFeedback.getMissingConcepts().stream())
                .map(String::strip)
                .filter(concept -> !concept.isEmpty())
                .forEach(concept -> missedCountByConcept.merge(concept, 1, Integer::sum));
        return missedCountByConcept.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(MISSED_CONCEPT_LIMIT)
                .map(entry -> new MissedConcept(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** "답변이 아쉬운 부분": 점수가 낮았던 최근 주관식 답변 */
    private List<RegretfulAnswer> findRegretfulAnswers(List<AnswerRecord> answers, Map<Long, AiFeedback> aiFeedbackByAnswerId) {
        return answers.stream()
                .filter(AnswerRecord::isSubjective)
                .filter(answer -> answer.getEffectiveScore() != null && answer.getEffectiveScore() < WEAK_SCORE_THRESHOLD)
                .sorted(Comparator.comparing(AnswerRecord::getAnsweredAt).reversed())
                .limit(REGRETFUL_ANSWER_LIMIT)
                .map(answer -> {
                    AiFeedback aiFeedback = aiFeedbackByAnswerId.get(answer.getId());
                    String answerText = answer.getAnswerText();
                    String preview = answerText.length() <= PREVIEW_LENGTH ? answerText : answerText.substring(0, PREVIEW_LENGTH) + "…";
                    return new RegretfulAnswer(answer.getId(), answer.getQuestion().getTopic(), answer.getQuestion().getCategory().getDisplayName(),
                            preview, answer.getEffectiveScore(), aiFeedback == null ? null : aiFeedback.getSummary(), answer.getAnsweredAt());
                })
                .toList();
    }
}
