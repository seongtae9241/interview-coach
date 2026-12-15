package com.interviewcoach.domain.practice.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 면접이 끝난 뒤 보는 총평: 문항별 결과와 평균 */
public record SessionSummaryResponse(
        Long sessionId,
        String status,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        int totalQuestionCount,
        int answeredCount,
        int multipleChoiceCorrectCount,
        int multipleChoiceCount,
        Integer subjectiveAverageScore,
        List<ItemSummary> items
) {
    public record ItemSummary(int sequence, Long questionId, String topic, String categoryDisplayName, String answerMode,
                              Long answerRecordId, Boolean correct, Integer score, boolean skipped) {
    }
}
