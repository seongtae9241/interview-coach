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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
                        .content("{\"loginId\":\"security_test\",\"password\":\"password123!\",\"nickname\":\"보안\",\"agreePrivacy\":true}"))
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

    /** 테스트끼리 IP 당 가입 횟수 제한(1분 10번)을 나눠 쓰지 않도록 아이디마다 다른 IP 로 보낸다 */
    private Cookie signUp(String loginId) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .header("CF-Connecting-IP", "198.51.100." + Math.floorMod(loginId.hashCode(), 250))
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123!\",\"nickname\":\"보안\",\"agreePrivacy\":true}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("IC_SESSION");
    }

    @Test
    @DisplayName("개인정보 처리방침에 동의하지 않으면 가입할 수 없다")
    void signupRequiresPrivacyConsent() throws Exception {
        mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"no_consent\",\"password\":\"password123!\",\"nickname\":\"동의\",\"agreePrivacy\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("로그아웃하면 그 전에 받은 토큰은 쿠키를 다시 넣어도 거절된다 (유출된 쿠키 무효화)")
    void logoutRevokesIssuedTokens() throws Exception {
        Cookie stolenCookie = signUp("logout_test");
        mockMvc.perform(get("/api/dashboard").cookie(stolenCookie)).andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(stolenCookie)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/dashboard").cookie(stolenCookie)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("탈퇴는 비밀번호를 확인한 뒤에만 되고, 탈퇴하면 토큰과 로그인이 모두 막힌다")
    void deleteAccountRemovesMember() throws Exception {
        Cookie loginCookie = signUp("delete_test");

        mockMvc.perform(delete("/api/auth/me").with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong-password1\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/dashboard").cookie(loginCookie)).andExpect(status().isOk());

        mockMvc.perform(delete("/api/auth/me").with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"password123!\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/dashboard").cookie(loginCookie)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"delete_test\",\"password\":\"password123!\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("API 응답은 브라우저 캐시에 남지 않고, 쓰지 않는 브라우저 기능은 막는다")
    void privacyHeadersArePresent() throws Exception {
        Cookie loginCookie = signUp("header_test");
        mockMvc.perform(get("/api/dashboard").cookie(loginCookie))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(header().string("Permissions-Policy", org.hamcrest.Matchers.containsString("camera=()")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
