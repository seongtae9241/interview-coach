package com.interviewcoach.domain.feedback.dto;

import com.interviewcoach.domain.feedback.domain.AiFeedback;

import java.time.LocalDateTime;
import java.util.List;

public record AiFeedbackResponse(
        Long answerRecordId,
        int score,
        String summary,
        List<String> strengths,
        List<String> improvements,
        List<String> missingConcepts,
        String improvedAnswer,
        String followUpQuestion,
        String modelName,
        LocalDateTime createdAt
) {
    public static AiFeedbackResponse from(AiFeedback aiFeedback) {
        return new AiFeedbackResponse(aiFeedback.getAnswerRecordId(), aiFeedback.getScore(), aiFeedback.getSummary(),
                aiFeedback.getStrengths(), aiFeedback.getImprovements(), aiFeedback.getMissingConcepts(),
                aiFeedback.getImprovedAnswer(), aiFeedback.getFollowUpQuestion(), aiFeedback.getModelName(), aiFeedback.getCreatedAt());
    }
}
