package com.interviewcoach.domain.practice.dto;

/**
 * 면접 진행 상태.
 *
 * @param currentQuestion 진행 중이면 지금 질문, 끝났으면 null
 * @param currentResult   지금 질문에 이미 답했으면 그 결과 (새로고침해도 결과가 다시 보이게)
 */
public record InterviewSessionResponse(
        Long sessionId,
        String status,
        int totalQuestionCount,
        int currentSequence,
        InterviewQuestionResponse currentQuestion,
        AnswerResultResponse currentResult
) {
}
