package com.interviewcoach.domain.feedback.infrastructure;

import java.util.List;

/** AI 에게 넘기는 채점 재료: 질문, 모범답안, 핵심 개념, 지원자 답변 */
public record AnswerReviewInput(
        String categoryDisplayName,
        String topic,
        String interviewerQuestion,
        String modelAnswer,
        List<String> keyConcepts,
        String candidateAnswer
) {
}
