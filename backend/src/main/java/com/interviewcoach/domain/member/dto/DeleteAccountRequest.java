package com.interviewcoach.domain.member.dto;

import jakarta.validation.constraints.NotBlank;

/** 회원 탈퇴 요청. 쿠키만 훔친 사람이 계정을 지우지 못하도록 비밀번호를 한 번 더 받는다 */
public record DeleteAccountRequest(
        @NotBlank(message = "비밀번호를 입력해 주세요.")
        String password
) {
}
