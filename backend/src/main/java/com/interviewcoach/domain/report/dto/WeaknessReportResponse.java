package com.interviewcoach.domain.report.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 약점 분석 리포트: "어느 분야가 약한지 / 어떤 개념을 자주 빠뜨리는지 / 어떤 답변이 아쉬웠는지".
 */
public record WeaknessReportResponse(
        int totalQuestionCount,
        int seenQuestionCount,
        int subjectiveUnlockedCount,
        long totalAnswerCount,
        Integer multipleChoiceAccuracy,
        Integer subjectiveAverageScore,
        long dueReviewCount,
        List<CategoryStat> categoryStats,
        List<WeakQuestion> weakQuestions,
        List<MissedConcept> frequentlyMissedConcepts,
        List<RegretfulAnswer> regretfulAnswers
) {
    /**
     * @param level "보강 필요" / "보통" / "양호" / "기록 부족"
     */
    public record CategoryStat(String category, String displayName, String groupName, int totalQuestions, int seenQuestions,
                               int multipleChoiceAttempts, Integer multipleChoiceAccuracy, int subjectiveAttempts,
                               Integer subjectiveAverageScore, String level) {
    }

    public record WeakQuestion(Long questionId, String topic, String categoryDisplayName, String currentMode,
                               Integer latestScore, int attemptCount, LocalDateTime nextReviewAt) {
    }

    public record MissedConcept(String concept, int missedCount) {
    }

    public record RegretfulAnswer(Long answerRecordId, String topic, String categoryDisplayName, String answerPreview,
                                  Integer score, String aiSummary, LocalDateTime answeredAt) {
    }
}
