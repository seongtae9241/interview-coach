package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 회원 한 명이 질문 하나를 얼마나 익혔는지 (회원 × 질문 당 한 줄).
 *
 * <p>복습 규칙 (간단한 간격 반복)
 * <ul>
 *   <li>객관식 정답 → 주관식 단계로 올라가고 바로 다음 면접에 다시 나온다</li>
 *   <li>객관식 오답 → 10분 뒤 다시 객관식</li>
 *   <li>주관식 80점 이상 → 연속 성공 횟수에 따라 1·3·7·14·30일 뒤 복습</li>
 *   <li>주관식 50~79점 → 1일 뒤 복습, 연속 성공 초기화</li>
 *   <li>주관식 50점 미만 → 10분 뒤 다시</li>
 * </ul>
 * "기억이 흐려질 때쯤 다시 묻는다" 가 목표라, 잘 아는 질문일수록 간격이 길어진다.
 */
@Getter
@Entity
@Table(name = "question_progress", uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "question_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionProgress {

    public static final int GOOD_SCORE_THRESHOLD = 80;
    public static final int PASSABLE_SCORE_THRESHOLD = 50;
    private static final Duration RETRY_SOON_INTERVAL = Duration.ofMinutes(10);
    private static final int[] REVIEW_INTERVAL_DAYS_BY_STREAK = {1, 3, 7, 14, 30};

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    /** 지금 이 질문을 어떤 방식으로 물어야 하는지 */
    @Enumerated(EnumType.STRING)
    @Column(name = "current_mode", nullable = false, length = 20)
    private AnswerMode currentMode;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    /** 주관식에서 80점 이상을 연속으로 받은 횟수 (복습 간격 계산용) */
    @Column(name = "good_answer_streak", nullable = false)
    private int goodAnswerStreak;

    /** 가장 최근 주관식 점수 (AI 첨삭을 받으면 AI 점수로 덮어쓴다) */
    @Column(name = "latest_score")
    private Integer latestScore;

    @Column(name = "next_review_at", nullable = false)
    private LocalDateTime nextReviewAt;

    @Column(name = "last_answered_at")
    private LocalDateTime lastAnsweredAt;

    private QuestionProgress(Long memberId, Question question, LocalDateTime now) {
        this.memberId = memberId;
        this.question = question;
        this.currentMode = AnswerMode.MULTIPLE_CHOICE;
        this.nextReviewAt = now;
    }

    public static QuestionProgress start(Long memberId, Question question, LocalDateTime now) {
        return new QuestionProgress(memberId, question, now);
    }

    public void recordMultipleChoiceResult(boolean answeredCorrectly, LocalDateTime answeredAt) {
        this.attemptCount++;
        this.lastAnsweredAt = answeredAt;
        if (answeredCorrectly) {
            this.currentMode = AnswerMode.SUBJECTIVE;
            this.nextReviewAt = answeredAt; // 개념을 떠올렸으니 바로 말로 설명해 보게 한다
        } else {
            this.nextReviewAt = answeredAt.plus(RETRY_SOON_INTERVAL);
        }
    }

    public void recordSubjectiveScore(int answerScore, LocalDateTime answeredAt) {
        this.attemptCount++;
        this.lastAnsweredAt = answeredAt;
        rescheduleByScore(answerScore, answeredAt);
    }

    /**
     * AI 첨삭 점수가 나중에 도착하면 키워드 점수 대신 그 점수로 일정을 다시 잡는다.
     * (같은 답변을 두 번 세지 않도록 시도 횟수·연속 성공은 직전 기록을 되돌린 뒤 다시 계산)
     */
    public void correctLatestScoreWithAi(int keywordScore, int aiScore, LocalDateTime answeredAt) {
        if (keywordScore >= GOOD_SCORE_THRESHOLD && goodAnswerStreak > 0) {
            this.goodAnswerStreak--;
        }
        rescheduleByScore(aiScore, answeredAt);
    }

    private void rescheduleByScore(int answerScore, LocalDateTime answeredAt) {
        this.latestScore = answerScore;
        if (answerScore >= GOOD_SCORE_THRESHOLD) {
            int intervalIndex = Math.min(goodAnswerStreak, REVIEW_INTERVAL_DAYS_BY_STREAK.length - 1);
            this.nextReviewAt = answeredAt.plusDays(REVIEW_INTERVAL_DAYS_BY_STREAK[intervalIndex]);
            this.goodAnswerStreak++;
        } else if (answerScore >= PASSABLE_SCORE_THRESHOLD) {
            this.goodAnswerStreak = 0;
            this.nextReviewAt = answeredAt.plusDays(1);
        } else {
            this.goodAnswerStreak = 0;
            this.nextReviewAt = answeredAt.plus(RETRY_SOON_INTERVAL);
        }
    }

    public boolean isDueForReview(LocalDateTime now) {
        return !nextReviewAt.isAfter(now);
    }
}
