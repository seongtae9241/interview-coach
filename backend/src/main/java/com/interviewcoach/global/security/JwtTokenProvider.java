package com.interviewcoach.global.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Date;
import java.util.Optional;

/**
 * JWT 발급·검증과 로그인 쿠키 생성을 맡는다.
 *
 * <p>토큰을 localStorage 가 아닌 HttpOnly 쿠키에 두는 이유:
 * 자바스크립트가 읽을 수 없으므로 XSS 가 생겨도 토큰 자체를 훔쳐 가기 어렵다.
 * 대신 쿠키는 자동 전송되므로 CSRF 대비(SameSite + CSRF 토큰)를 SecurityConfig 에서 함께 한다.
 */
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private static final int MINIMUM_SECRET_BYTES = 32;
    private static final String NICKNAME_CLAIM = "nickname";

    private final JwtProperties jwtProperties;
    private final Clock applicationClock;
    private SecretKey signingKey;

    /** 서명 키가 너무 짧으면 서버를 아예 띄우지 않는다 (약한 키로 운영되는 사고 방지) */
    @PostConstruct
    void initializeSigningKey() {
        byte[] secretBytes = jwtProperties.secret() == null ? new byte[0] : jwtProperties.secret().getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET 은 32바이트 이상이어야 합니다. 환경변수를 확인하세요.");
        }
        this.signingKey = Keys.hmacShaKeyFor(secretBytes);
    }

    public String issueAccessToken(Long memberId, String nickname) {
        Date issuedAt = Date.from(applicationClock.instant());
        Date expiresAt = Date.from(applicationClock.instant().plus(jwtProperties.accessTokenTtl()));
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim(NICKNAME_CLAIM, nickname)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(signingKey)
                .compact();
    }

    /** 서명·만료가 올바른 토큰이면 LoginMember 를, 아니면 빈 값을 돌려준다 (예외를 밖으로 던지지 않는다) */
    public Optional<LoginMember> parseLoginMember(String accessToken) {
        try {
            Claims tokenClaims = Jwts.parser()
                    .verifyWith(signingKey)
                    .clock(() -> Date.from(applicationClock.instant()))
                    .build()
                    .parseSignedClaims(accessToken)
                    .getPayload();
            return Optional.of(new LoginMember(Long.valueOf(tokenClaims.getSubject()), tokenClaims.get(NICKNAME_CLAIM, String.class)));
        } catch (JwtException | IllegalArgumentException invalidToken) {
            return Optional.empty();
        }
    }

    /** 로그인 성공 시 내려 줄 쿠키: HttpOnly + SameSite=Lax + (운영) Secure */
    public ResponseCookie createLoginCookie(String accessToken) {
        return ResponseCookie.from(jwtProperties.cookieName(), accessToken)
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(jwtProperties.accessTokenTtl())
                .build();
    }

    /** 로그아웃 시 같은 이름의 쿠키를 즉시 만료시킨다 */
    public ResponseCookie createLogoutCookie() {
        return ResponseCookie.from(jwtProperties.cookieName(), "")
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }

    public String getCookieName() {
        return jwtProperties.cookieName();
    }
}
