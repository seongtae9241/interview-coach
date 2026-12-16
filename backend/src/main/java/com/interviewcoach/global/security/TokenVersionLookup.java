package com.interviewcoach.global.security;

import java.util.Optional;

/**
 * 회원의 현재 토큰 버전을 알려 준다. 회원이 없으면(탈퇴) 빈 값.
 * 보안 필터(global)가 회원 도메인 클래스를 직접 알지 않도록 인터페이스로 둔다.
 */
public interface TokenVersionLookup {

    Optional<Integer> currentTokenVersion(Long memberId);
}
