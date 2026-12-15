package com.interviewcoach.domain.report.dto;

/** 첫 화면 요약 */
public record DashboardResponse(
        String nickname,
        int totalQuestionCount,
        int seenQuestionCount,
        int subjectiveUnlockedCount,
        long dueReviewCount,
        long totalAnswerCount,
        long inProgressInterviewCount,
        boolean aiAvailable,
        int aiRemainingToday
) {
}
