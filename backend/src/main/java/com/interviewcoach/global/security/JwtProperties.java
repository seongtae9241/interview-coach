package com.interviewcoach.global.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 로그인 토큰 설정 (application.yml 의 app.jwt.*).
 *
 * @param secret          HMAC 서명 키. 운영에서는 환경변수 JWT_SECRET 으로만 넣는다 (32바이트 이상).
 * @param accessTokenTtl  토큰 유효 기간
 * @param cookieName      토큰을 담는 쿠키 이름
 * @param cookieSecure    HTTPS 에서만 쿠키 전송 (운영 true, 로컬 http 개발 false)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, String cookieName, boolean cookieSecure) {

    /** 실수로 로그에 찍혀도 서명 키가 드러나지 않게 한다 */
    @Override
    public String toString() {
        return "JwtProperties[secret=****, accessTokenTtl=" + accessTokenTtl + ", cookieName=" + cookieName + ", cookieSecure=" + cookieSecure + "]";
    }
}
