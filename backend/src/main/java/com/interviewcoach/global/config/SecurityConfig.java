package com.interviewcoach.global.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.global.ratelimit.RateLimitFilter;
import com.interviewcoach.global.security.CsrfCookieFilter;
import com.interviewcoach.global.security.JsonAuthenticationEntryPoint;
import com.interviewcoach.global.security.JwtAuthenticationFilter;
import com.interviewcoach.global.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

/**
 * 보안 설정의 중심.
 *
 * <ol>
 *   <li>세션을 쓰지 않는다(STATELESS). 로그인 상태는 HttpOnly 쿠키의 JWT 로만 판단.</li>
 *   <li>CSRF: 쿠키 인증이므로 켠다. XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더로 되돌려 보내야 POST 가 통과한다.</li>
 *   <li>보안 헤더: CSP(외부 스크립트 금지), 클릭재킹 방지, HSTS, Referrer 최소화.</li>
 *   <li>요청 제한: 로그인 무차별 대입, AI API 비용 폭주를 RateLimitFilter 로 막는다.</li>
 * </ol>
 * 프런트(React 빌드 결과)는 같은 서버에서 서빙하므로 CORS 를 열 필요가 없다 → 다른 출처의 호출은 브라우저가 막는다.
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                    + "font-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'";

    private final JwtTokenProvider jwtTokenProvider;
    private final JsonAuthenticationEntryPoint jsonAuthenticationEntryPoint;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokenRepository.setCookieCustomizer(cookie -> cookie.sameSite("Lax").path("/"));

        httpSecurity
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        // SPA 가 쿠키 값을 그대로 헤더에 담아 보내므로 BREACH 마스킹 없는 기본 핸들러를 쓴다
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        // JWT 필터가 매 요청마다 인증을 채우므로, 기본 전략은 이를 "새 로그인"으로 보고 CSRF 쿠키를 매번 지워 버린다.
                        // 서버 세션이 없는 구조라 아무것도 하지 않는 전략으로 바꾼다. SameSite=Lax 쿠키 + 헤더 대조로 CSRF 방어는 그대로 유지된다.
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy()))
                .formLogin(formLogin -> formLogin.disable())
                .httpBasic(httpBasic -> httpBasic.disable())
                .logout(logout -> logout.disable())
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .frameOptions(frameOptions -> frameOptions.deny())
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31_536_000)))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf", "/api/health").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()) // 그 밖은 React 정적 파일
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint)
                        .accessDeniedHandler(jsonAuthenticationEntryPoint))
                .addFilterBefore(new JwtAuthenticationFilter(jwtTokenProvider), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new RateLimitFilter(objectMapper), JwtAuthenticationFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class);

        return httpSecurity.build();
    }

    /** 비밀번호는 BCrypt(솔트 포함 단방향 해시)로만 저장한다 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
