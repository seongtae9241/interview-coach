package com.interviewcoach.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Spring Security 6 는 CSRF 토큰을 "필요할 때만" 만든다.
 * SPA 는 첫 화면부터 XSRF-TOKEN 쿠키가 있어야 POST 를 보낼 수 있으므로, 매 요청에서 토큰을 한 번 읽어 쿠키가 내려가게 한다.
 */
public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        CsrfToken deferredCsrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (deferredCsrfToken != null) {
            deferredCsrfToken.getToken();
        }
        filterChain.doFilter(request, response);
    }
}
