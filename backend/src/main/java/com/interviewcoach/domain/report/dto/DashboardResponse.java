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
        /** 이 계정에 남은 AI 예산 (달러) */
        java.math.BigDecimal aiRemainingUsd
) {
}
