package com.interviewcoach.global.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.Cookie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 인증·CSRF·쿠키 보안 설정이 실제로 동작하는지 확인 (H2 + Flyway + 시드까지 함께 뜬다) */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("로그인하지 않으면 API 는 401")
    void apiRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("CSRF 토큰 없이 보내는 POST 는 403")
    void postWithoutCsrfIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"someone\",\"password\":\"password123\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("가입하면 HttpOnly 로그인 쿠키가 발급되고, 그 쿠키로 대시보드를 볼 수 있다")
    void signupIssuesHttpOnlyCookie() throws Exception {
        MockHttpServletResponse signupResponse = mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"security_test\",\"password\":\"password123!\",\"nickname\":\"보안\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        Cookie loginCookie = signupResponse.getCookie("IC_SESSION");
        assertThat(loginCookie).isNotNull();
        assertThat(loginCookie.isHttpOnly()).isTrue();
        assertThat(signupResponse.getHeader("Set-Cookie")).contains("SameSite=Lax");

        mockMvc.perform(get("/api/dashboard").cookie(loginCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("보안"))
                .andExpect(jsonPath("$.totalQuestionCount").isNumber());
    }

    @Test
    @DisplayName("위조된 토큰 쿠키는 인증되지 않는다")
    void forgedTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/dashboard").cookie(new Cookie("IC_SESSION", "eyJhbGciOiJIUzM4NCJ9.eyJzdWIiOiIxIn0.forged")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("객관식 질문 응답에는 정답 정보가 들어 있지 않다")
    void questionResponseHidesAnswer() throws Exception {
        // 정답 노출 방지는 InterviewQuestionResponse 의 필드 구성으로 보장된다 (correct 필드 없음)
        assertThat(com.interviewcoach.domain.practice.dto.InterviewQuestionResponse.class.getRecordComponents())
                .noneMatch(component -> component.getName().toLowerCase().contains("correct")
                        || component.getName().toLowerCase().contains("modelanswer"));
    }

    @Test
    @DisplayName("IP(CF-Connecting-IP)를 바꿔 가며 같은 아이디로 로그인을 시도해도 11번째부터는 429 로 막힌다")
    void loginBruteForceIsLimitedPerLoginId() throws Exception {
        for (int attempt = 1; attempt <= 11; attempt++) {
            mockMvc.perform(post("/api/auth/login").with(csrf())
                            .header("CF-Connecting-IP", "203.0.113." + attempt)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"loginId\":\"brute_target\",\"password\":\"wrong-password\"}"))
                    .andExpect(attempt <= 10 ? status().isUnauthorized() : status().isTooManyRequests());
        }
    }
}
