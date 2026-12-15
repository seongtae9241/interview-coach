package com.interviewcoach.domain.practice;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.QuestionProgress;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionProgressTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 9, 0);

    @Test
    @DisplayName("객관식을 맞히면 다음부터 주관식으로 바로 출제된다")
    void correctChoicePromotesToSubjective() {
        QuestionProgress progress = QuestionProgress.start(1L, null, NOW);

        progress.recordMultipleChoiceResult(true, NOW);

        assertThat(progress.getCurrentMode()).isEqualTo(AnswerMode.SUBJECTIVE);
        assertThat(progress.isDueForReview(NOW)).isTrue();
    }

    @Test
    @DisplayName("객관식을 틀리면 객관식 그대로 10분 뒤 다시 나온다")
    void wrongChoiceRetriesSoon() {
        QuestionProgress progress = QuestionProgress.start(1L, null, NOW);

        progress.recordMultipleChoiceResult(false, NOW);

        assertThat(progress.getCurrentMode()).isEqualTo(AnswerMode.MULTIPLE_CHOICE);
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusMinutes(10));
    }

    @Test
    @DisplayName("주관식을 연속으로 잘 답하면 복습 간격이 1일 → 3일 → 7일로 늘어난다")
    void goodAnswersStretchReviewInterval() {
        QuestionProgress progress = QuestionProgress.start(1L, null, NOW);
        progress.recordMultipleChoiceResult(true, NOW);

        progress.recordSubjectiveScore(90, NOW);
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusDays(1));
        progress.recordSubjectiveScore(85, NOW);
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusDays(3));
        progress.recordSubjectiveScore(95, NOW);
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusDays(7));
    }

    @Test
    @DisplayName("주관식 점수가 낮으면 연속 기록이 끊기고 곧바로 다시 나온다")
    void poorAnswerResetsStreak() {
        QuestionProgress progress = QuestionProgress.start(1L, null, NOW);
        progress.recordMultipleChoiceResult(true, NOW);
        progress.recordSubjectiveScore(90, NOW);

        progress.recordSubjectiveScore(30, NOW);

        assertThat(progress.getGoodAnswerStreak()).isZero();
        assertThat(progress.getNextReviewAt()).isEqualTo(NOW.plusMinutes(10));
    }
}
