package com.interviewcoach.domain.practice.application;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.InterviewSession.PlannedQuestion;
import com.interviewcoach.domain.practice.domain.QuestionProgress;
import com.interviewcoach.domain.practice.domain.QuestionProgressRepository;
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
 *   <li>복습할 때가 된 질문 (잊어버리기 전에 다시) — 최대 60%</li>
 *   <li>아직 한 번도 안 본 질문 — 쉬운 것부터</li>
 *   <li>그래도 모자라면 복습 시기가 남은 질문 중 점수가 낮은 것</li>
 * </ol>
 * 고른 뒤 순서를 섞어 실제 면접처럼 분야가 섞여 나오게 한다.
 * 기초만 고르면(basicOnly) 난이도 1 질문 안에서만, 오답만 고르면(onlyQuestionIds) 그 질문들 안에서만 위 순서로 고른다.
 * 각 질문의 답변 방식은 학습 단계(QuestionProgress.currentMode)를 따른다 — 처음 보는 질문은 객관식.
 */
@Component
@RequiredArgsConstructor
public class QuestionPicker {

    private static final double MAX_REVIEW_RATIO = 0.6;

    private final QuestionRepository questionRepository;
    private final QuestionProgressRepository questionProgressRepository;
    private final Random questionShuffleRandom = new Random();

    private static final int BASIC_DIFFICULTY = 1;

    public List<PlannedQuestion> pickQuestions(Long memberId, List<QuestionCategory> categories, int questionCount,
                                               boolean basicOnly, LocalDateTime now) {
        return pickQuestions(memberId, categories, questionCount, basicOnly, null, now);
    }

    /**
     * @param onlyQuestionIds null 이 아니면 이 질문들 안에서만 고른다 (오답 다시 풀기)
     */
    public List<PlannedQuestion> pickQuestions(Long memberId, List<QuestionCategory> categories, int questionCount,
                                               boolean basicOnly, Set<Long> onlyQuestionIds, LocalDateTime now) {
        List<Question> candidateQuestions = questionRepository.findAllByCategoryInOrderByCodeAsc(categories).stream()
                .filter(question -> !basicOnly || question.getDifficulty() == BASIC_DIFFICULTY)
                .filter(question -> onlyQuestionIds == null || onlyQuestionIds.contains(question.getId()))
                .toList();
        Map<Long, QuestionProgress> progressByQuestionId = questionProgressRepository.findAllWithQuestion(memberId, categories).stream()
                .collect(Collectors.toMap(progress -> progress.getQuestion().getId(), Function.identity()));

        List<Question> dueReviewQuestions = candidateQuestions.stream()
                .filter(question -> progressByQuestionId.containsKey(question.getId()))
                .filter(question -> progressByQuestionId.get(question.getId()).isDueForReview(now))
                .sorted(Comparator.comparing(question -> progressByQuestionId.get(question.getId()).getNextReviewAt()))
                .toList();

        List<Question> unseenQuestions = new ArrayList<>(candidateQuestions.stream()
                .filter(question -> !progressByQuestionId.containsKey(question.getId()))
                .toList());
        Collections.shuffle(unseenQuestions, questionShuffleRandom);
        unseenQuestions.sort(Comparator.comparingInt(Question::getDifficulty)); // 안정 정렬이라 같은 난이도 안에서는 섞인 순서 유지

        List<Question> notYetDueQuestions = candidateQuestions.stream()
                .filter(question -> progressByQuestionId.containsKey(question.getId()))
                .filter(question -> !progressByQuestionId.get(question.getId()).isDueForReview(now))
                .sorted(Comparator.comparing(question -> {
                    Integer latestScore = progressByQuestionId.get(question.getId()).getLatestScore();
                    return latestScore == null ? -1 : latestScore;
                }))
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

    private void fillUpTo(Set<Question> pickedQuestions, List<Question> sourceQuestions, int targetCount) {
        for (Question sourceQuestion : sourceQuestions) {
            if (pickedQuestions.size() >= targetCount) {
                return;
            }
            pickedQuestions.add(sourceQuestion);
        }
    }
}
