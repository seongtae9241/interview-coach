package com.interviewcoach.domain.practice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.practice.domain.InterviewSessionItem;
import com.interviewcoach.domain.practice.domain.InterviewSessionRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** "기초만" 옵션으로 면접을 시작하면 난이도 1 질문만 나오는지 확인한다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class BasicOnlyInterviewIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private InterviewSessionRepository interviewSessionRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    @DisplayName("기초만 고르면 출제된 질문이 모두 난이도 1이다")
    void basicOnlyPicksDifficultyOneQuestions() throws Exception {
        Cookie loginCookie = signUp("basic_only_user");

        long sessionId = startInterview(loginCookie, "{\"categories\":[\"JAVA\",\"DATABASE\"],\"questionCount\":30,\"basicOnly\":true}");

        List<Integer> pickedDifficulties = pickedDifficulties(sessionId);
        assertThat(pickedDifficulties).isNotEmpty().allMatch(difficulty -> difficulty == 1);
    }

    @Test
    @DisplayName("기초만을 보내지 않으면 전체 난이도에서 출제한다 (예전 화면과 호환)")
    void withoutBasicOnlyPicksAllDifficulties() throws Exception {
        Cookie loginCookie = signUp("all_level_user");

        long sessionId = startInterview(loginCookie, "{\"categories\":[\"JAVA\",\"DATABASE\"],\"questionCount\":100}");

        assertThat(pickedDifficulties(sessionId)).anyMatch(difficulty -> difficulty > 1);
    }

    @Test
    @DisplayName("난이도 범위를 2~3으로 고르면 기초(1) 질문은 나오지 않는다")
    void difficultyRangeFiltersQuestions() throws Exception {
        Cookie loginCookie = signUp("range_user");

        long sessionId = startInterview(loginCookie,
                "{\"categories\":[\"JAVA\",\"DATABASE\"],\"questionCount\":40,\"minDifficulty\":2,\"maxDifficulty\":3}");

        assertThat(pickedDifficulties(sessionId)).isNotEmpty().allMatch(difficulty -> difficulty >= 2 && difficulty <= 3);
    }

    @Test
    @DisplayName("최소 난이도가 최대 난이도보다 크면 400")
    void invertedDifficultyRangeIsRejected() throws Exception {
        Cookie loginCookie = signUp("bad_range_user");

        mockMvc.perform(post("/api/interviews").with(csrf()).cookie(loginCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"categories\":[\"JAVA\"],\"questionCount\":10,\"minDifficulty\":3,\"maxDifficulty\":1}"))
                .andExpect(status().isBadRequest());
    }

    private List<Integer> pickedDifficulties(long sessionId) {
        return transactionTemplate.execute(status -> interviewSessionRepository.findById(sessionId).orElseThrow()
                .getItems().stream()
                .map(InterviewSessionItem::getQuestion)
                .map(question -> question.getDifficulty())
                .toList());
    }

    private long startInterview(Cookie loginCookie, String requestBody) throws Exception {
        String body = mockMvc.perform(post("/api/interviews").with(csrf()).cookie(loginCookie)
                        .contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("sessionId").asLong();
    }

    private Cookie signUp(String loginId) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .header("CF-Connecting-IP", "10.77.0." + Math.abs(loginId.hashCode() % 250)) // 회원가입 IP 제한(분당 10회)을 테스트끼리 나눠 쓰지 않게
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123!\",\"nickname\":\"기초\",\"agreePrivacy\":true}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("IC_SESSION");
    }
}
