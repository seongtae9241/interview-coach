package com.interviewcoach.domain.practice.dto;

import com.interviewcoach.domain.practice.domain.AnswerRecord;

import java.time.LocalDateTime;

/** 답변 모아보기 목록의 한 줄 */
public record AnswerHistoryItemResponse(
        Long answerRecordId,
        Long questionId,
        String category,
        String categoryDisplayName,
        String topic,
        String interviewerQuestion,
        String answerMode,
        Boolean correct,
        Integer keywordScore,
        Integer aiScore,
        String answerPreview,
        LocalDateTime answeredAt
) {
    private static final int PREVIEW_LENGTH = 80;

    public static AnswerHistoryItemResponse from(AnswerRecord answerRecord) {
        String fullText = answerRecord.isSubjective() ? answerRecord.getAnswerText() : answerRecord.getSelectedChoiceContent();
        String answerPreview = fullText == null ? "" : fullText.length() <= PREVIEW_LENGTH ? fullText : fullText.substring(0, PREVIEW_LENGTH) + "…";
        var question = answerRecord.getQuestion();
        return new AnswerHistoryItemResponse(answerRecord.getId(), question.getId(), question.getCategory().name(),
                question.getCategory().getDisplayName(), question.getTopic(), question.getInterviewerQuestion(),
                answerRecord.getAnswerMode().name(), answerRecord.getCorrect(), answerRecord.getKeywordScore(),
                answerRecord.getAiScore(), answerPreview, answerRecord.getAnsweredAt());
    }
}
