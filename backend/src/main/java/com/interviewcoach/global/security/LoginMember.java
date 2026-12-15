package com.interviewcoach.global.security;

/**
 * 로그인한 회원의 최소 정보. JWT 에서 꺼내 SecurityContext 에 넣고,
 * 컨트롤러에서는 @AuthenticationPrincipal LoginMember loginMember 로 받아 쓴다.
 * (DB 를 다시 조회하지 않도록 id 와 닉네임만 담는다)
 */
public record LoginMember(Long memberId, String nickname) {
}
