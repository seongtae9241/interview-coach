package com.interviewcoach.domain.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "아이디를 입력해 주세요.") @Size(max = 30) String loginId,
        @NotBlank(message = "비밀번호를 입력해 주세요.") @Size(max = 64) String password
) {
}
