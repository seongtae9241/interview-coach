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
    private static final String TOKEN_VERSION_CLAIM = "ver";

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

    public String issueAccessToken(Long memberId, String nickname, int tokenVersion) {
        Date issuedAt = Date.from(applicationClock.instant());
        Date expiresAt = Date.from(applicationClock.instant().plus(jwtProperties.accessTokenTtl()));
        return Jwts.builder()
                .subject(String.valueOf(memberId))
                .claim(NICKNAME_CLAIM, nickname)
                .claim(TOKEN_VERSION_CLAIM, tokenVersion)
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(signingKey)
                .compact();
    }

    /**
     * 서명·만료가 올바른 토큰이면 로그인 회원과 토큰 버전을, 아니면 빈 값을 돌려준다 (예외를 밖으로 던지지 않는다).
     * 토큰 버전이 DB 의 현재 값과 같은지는 JwtAuthenticationFilter 가 확인한다.
     */
    public Optional<VerifiedToken> parseToken(String accessToken) {
        try {
            Claims tokenClaims = Jwts.parser()
                    .verifyWith(signingKey)
                    .clock(() -> Date.from(applicationClock.instant()))
                    .build()
                    .parseSignedClaims(accessToken)
                    .getPayload();
            Integer tokenVersion = tokenClaims.get(TOKEN_VERSION_CLAIM, Integer.class);
            if (tokenVersion == null) {
                return Optional.empty(); // 버전이 없는 예전 토큰은 무효 처리 → 다시 로그인
            }
            LoginMember loginMember = new LoginMember(Long.valueOf(tokenClaims.getSubject()), tokenClaims.get(NICKNAME_CLAIM, String.class));
            return Optional.of(new VerifiedToken(loginMember, tokenVersion));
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

    /** 서명 확인을 통과한 토큰의 내용 */
    public record VerifiedToken(LoginMember loginMember, int tokenVersion) {
    }

    public String getCookieName() {
        return jwtProperties.cookieName();
    }
}
