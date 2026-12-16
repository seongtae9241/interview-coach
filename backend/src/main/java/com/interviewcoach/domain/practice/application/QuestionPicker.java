package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.InterviewSession.PlannedQuestion;
import com.interviewcoach.domain.practice.domain.QuestionProgress;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
import com.interviewcoach.domain.practice.dto.StartInterviewRequest.DifficultyRange;
import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.domain.question.domain.QuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 이번 면접에 낼 질문을 고른다.
 *
 * <p>우선순위
 * <ol>
 *   <li>복습할 때가 된 질문 (잊어버리기 전에 다시) — 최대 60%. 중요도 높은 것 먼저, 같으면 복습일이 오래된 것 먼저</li>
 *   <li>아직 한 번도 안 본 질문 — 중요도 가중 무작위 (단골 4 : 자주 2 : 가끔 1 의 비율로 뽑힐 확률이 높다)</li>
 *   <li>그래도 모자라면 복습 시기가 남은 질문 중 점수가 낮은 것 (같으면 중요도 높은 것)</li>
 * </ol>
 * 고른 뒤 순서를 섞어 실제 면접처럼 분야가 섞여 나오게 한다.
 * 후보는 처음부터 사용자가 고른 난이도 범위 안의 질문만이다. 중요도는 거르는 조건이 아니라 "얼마나 자주 나오나"에만 쓴다
 * — 가끔 나오는 질문도 언젠가는 나온다. 오답만 고르면(onlyQuestionIds) 그 질문들 안에서만 위 순서로 고른다.
 * 각 질문의 답변 방식은 학습 단계(QuestionProgress.currentMode)를 따른다 — 처음 보는 질문은 객관식.
 */
@Component
@RequiredArgsConstructor
public class QuestionPicker {

    private static final double MAX_REVIEW_RATIO = 0.6;

    private final QuestionRepository questionRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final Random questionShuffleRandom = new Random();

    public List<PlannedQuestion> pickQuestions(Long memberId, List<QuestionCategory> categories, int questionCount,
                                               DifficultyRange difficultyRange, LocalDateTime now) {
        return pickQuestions(memberId, categories, questionCount, difficultyRange, null, now);
    }

    /**
     * @param onlyQuestionIds null 이 아니면 이 질문들 안에서만 고른다 (오답 다시 풀기)
     */
    public List<PlannedQuestion> pickQuestions(Long memberId, List<QuestionCategory> categories, int questionCount,
                                               DifficultyRange difficultyRange, Set<Long> onlyQuestionIds, LocalDateTime now) {
        List<Question> candidateQuestions = questionRepository.findAllByCategoryInOrderByCodeAsc(categories).stream()
                .filter(question -> difficultyRange.contains(question.getDifficulty()))
                .filter(question -> onlyQuestionIds == null || onlyQuestionIds.contains(question.getId()))
                .toList();
        Map<Long, QuestionProgress> progressByQuestionId = questionProgressRepository.findAllWithQuestion(memberId, categories).stream()
                .collect(Collectors.toMap(progress -> progress.getQuestion().getId(), Function.identity()));

        List<Question> dueReviewQuestions = candidateQuestions.stream()
                .filter(question -> progressByQuestionId.containsKey(question.getId()))
                .filter(question -> progressByQuestionId.get(question.getId()).isDueForReview(now))
                .sorted(Comparator.comparingInt(Question::getImportance).reversed()
                        .thenComparing(question -> progressByQuestionId.get(question.getId()).getNextReviewAt()))
                .toList();

        List<Question> unseenQuestions = weightedShuffleByImportance(candidateQuestions.stream()
                .filter(question -> !progressByQuestionId.containsKey(question.getId()))
                .toList());

        List<Question> notYetDueQuestions = candidateQuestions.stream()
                .filter(question -> progressByQuestionId.containsKey(question.getId()))
                .filter(question -> !progressByQuestionId.get(question.getId()).isDueForReview(now))
                .sorted(Comparator.<Question, Integer>comparing(question -> {
                    Integer latestScore = progressByQuestionId.get(question.getId()).getLatestScore();
                    return latestScore == null ? -1 : latestScore;
                }).thenComparing(Comparator.comparingInt(Question::getImportance).reversed()))
                .toList();

        Set<Question> pickedQuestions = new LinkedHashSet<>();
        int reviewQuota = (int) Math.ceil(questionCount * MAX_REVIEW_RATIO);
        dueReviewQuestions.stream().limit(reviewQuota).forEach(pickedQuestions::add);
        fillUpTo(pickedQuestions, unseenQuestions, questionCount);
        fillUpTo(pickedQuestions, dueReviewQuestions, questionCount);
        fillUpTo(pickedQuestions, notYetDueQuestions, questionCount);

        List<Question> interviewOrder = new ArrayList<>(pickedQuestions);
        Collections.shuffle(interviewOrder, questionShuffleRandom);
        return interviewOrder.stream()
                .map(question -> {
                    QuestionProgress progress = progressByQuestionId.get(question.getId());
                    AnswerMode answerMode = progress == null ? AnswerMode.MULTIPLE_CHOICE : progress.getCurrentMode();
                    return new PlannedQuestion(question, answerMode);
                })
                .toList();
    }

    /**
     * 중요도 가중 무작위 순서. 앞쪽에 올수록 먼저 출제된다.
     *
     * <p>각 질문에 u^(1/w) (u 는 0~1 균등 난수, w 는 중요도 가중치) 를 매겨 큰 순으로 줄 세운다
     * (Efraimidis–Spirakis 가중 비복원 추출). 이렇게 하면 앞에서 k 개를 자른 결과가
     * "가중치에 비례하는 확률로 하나씩 뽑기를 k 번 반복"한 것과 같아진다.
     * 단골(4)은 가끔(1)보다 한 번에 뽑힐 확률이 4배라 자주 나오지만, 가끔 질문도 0 은 아니다.
     */
    List<Question> weightedShuffleByImportance(List<Question> questions) {
        Map<Question, Double> sortKeyByQuestion = new java.util.HashMap<>();
        for (Question question : questions) {
            double uniform = 1.0 - questionShuffleRandom.nextDouble(); // (0, 1] — 0 이면 키가 0 으로 뭉친다
            sortKeyByQuestion.put(question, Math.pow(uniform, 1.0 / importanceWeight(question.getImportance())));
        }
        List<Question> ordered = new ArrayList<>(questions);
        ordered.sort(Comparator.comparingDouble((Question question) -> sortKeyByQuestion.get(question)).reversed());
        return ordered;
    }

    /** 중요도 → 뽑힐 가중치. 3 단골 4 · 2 자주 2 · 1 가끔 1 */
    static int importanceWeight(int importance) {
        return switch (importance) {
            case 3 -> 4;
            case 2 -> 2;
            default -> 1;
        };
    }

    private void fillUpTo(Set<Question> pickedQuestions, List<Question> sourceQuestions, int targetCount) {
        for (Question sourceQuestion : sourceQuestions) {
            if (pickedQuestions.size() >= targetCount) {
                return;
            }
            pickedQuestions.add(sourceQuestion);
        }
    }
}
