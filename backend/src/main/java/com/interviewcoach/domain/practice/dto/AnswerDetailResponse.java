package com.interviewcoach.domain.practice.dto;

import java.time.LocalDateTime;
import java.util.List;

/** 답변 하나를 자세히: 내 답변, 모범답안, 키워드 결과. (AI 첨삭은 /api/answers/{id}/ai-feedback 에서 따로) */
public record AnswerDetailResponse(
        Long answerRecordId,
        Long questionId,
        String categoryDisplayName,
        String topic,
        String interviewerQuestion,
        String answerMode,
        String selectedChoiceContent,
        Boolean correct,
        String correctChoiceContent,
        String choiceExplanation,
        String answerText,
        Integer keywordScore,
        Integer aiScore,
        List<String> matchedKeywords,
        List<String> missingKeywords,
        String modelAnswer,
        List<String> followUpQuestions,
        LocalDateTime answeredAt
) {
}
