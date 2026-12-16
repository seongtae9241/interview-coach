package com.interviewcoach.domain.executive.dto;

import java.util.List;

/**
 * 질문 하나와 그 답변들.
 * intent(질문 의도)와 각 답변의 evaluation 은 평가를 공개할 수 있을 때만 채운다 (실전 모드는 면접이 끝난 뒤).
 */
public record ExecutiveTurnResponse(
        Long turnId,
        int sequenceNo,
        String kind,
        String questionType,
        String question,
        String intent,
        List<AttemptResponse> attempts
) {
    public record AttemptResponse(int attemptNo, String answer, Integer score, EvaluationResponse evaluation) {
    }
}
