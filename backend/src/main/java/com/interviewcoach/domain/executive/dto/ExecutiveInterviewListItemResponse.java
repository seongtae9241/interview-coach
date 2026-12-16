package com.interviewcoach.domain.executive.dto;

import java.time.LocalDateTime;

/** 임원 면접 목록 한 줄 */
public record ExecutiveInterviewListItemResponse(
        Long interviewId,
        String companyName,
        String positionName,
        String feedbackMode,
        int pressureLevel,
        String status,
        Integer firstAttemptScore,
        Integer bestAttemptScore,
        String verdict,
        LocalDateTime createdAt,
        LocalDateTime finishedAt
) {
}
