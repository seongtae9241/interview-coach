package com.interviewcoach.domain.practice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 주관식 답변. 길이 제한은 저장 공간뿐 아니라 AI 첨삭 비용 상한 역할도 한다. */
public record SubjectiveAnswerRequest(
        @NotBlank(message = "답변을 입력해 주세요.")
        @Size(max = 3000, message = "답변은 3000자 이하로 입력해 주세요.")
        String answerText
) {
}
