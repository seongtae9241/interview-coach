package com.interviewcoach.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;

/**
 * 요청마다 로그인 쿠키의 JWT 를 확인해, 유효하면 SecurityContext 에 로그인 회원을 넣는다.
 * 서명·만료에 더해, 토큰 버전이 DB 의 현재 값과 같아야 한다 → 로그아웃·탈퇴한 뒤의 토큰은 서명이 맞아도 거절된다.
 * 토큰이 없거나 잘못됐으면 아무것도 하지 않고 넘긴다 → 인증이 필요한 API 는 SecurityConfig 규칙에 따라 401.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenVersionLookup tokenVersionLookup;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        findAccessTokenCookie(request)
                .flatMap(jwtTokenProvider::parseToken)
                .filter(verifiedToken -> tokenVersionLookup.currentTokenVersion(verifiedToken.loginMember().memberId())
                        .map(currentVersion -> currentVersion == verifiedToken.tokenVersion())
                        .orElse(false))
                .map(JwtTokenProvider.VerifiedToken::loginMember)
                .ifPresent(loginMember -> {
                    var authentication = new UsernamePasswordAuthenticationToken(
                            loginMember, null, AuthorityUtils.createAuthorityList("ROLE_MEMBER"));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
        filterChain.doFilter(request, response);
    }

    private java.util.Optional<String> findAccessTokenCookie(HttpServletRequest request) {
        Cookie[] requestCookies = request.getCookies();
        if (requestCookies == null) {
            return java.util.Optional.empty();
        }
        return Arrays.stream(requestCookies)
                .filter(cookie -> jwtTokenProvider.getCookieName().equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(cookieValue -> !cookieValue.isBlank())
                .findFirst();
    }
}
