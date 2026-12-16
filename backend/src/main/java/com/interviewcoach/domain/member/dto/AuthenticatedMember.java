package com.interviewcoach.domain.member.dto;

/** 로그인·가입 결과: 화면에 내려 줄 회원 정보 + 토큰에 넣을 현재 토큰 버전 (버전은 응답 본문에 싣지 않는다) */
public record AuthenticatedMember(MemberResponse member, int tokenVersion) {
}
