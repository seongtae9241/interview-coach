package com.interviewcoach.domain.executive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 답변 (말로 하듯 써 주세요). 실제 면접 답변은 보통 1분 안팎 → 2,000자면 충분하다 */
public record ExecutiveAnswerRequest(
        @NotBlank(message = "답변을 입력해 주세요.")
        @Size(max = 2000, message = "답변은 2,000자 이내로 입력해 주세요.")
        String answer
) {
}
