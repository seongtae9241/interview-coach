package com.interviewcoach.domain.practice.dto;

import java.time.LocalDateTime;

public record SessionListItemResponse(Long sessionId, String status, LocalDateTime startedAt, int totalQuestionCount,
                                      int currentSequence, String categoriesDisplay) {
}
