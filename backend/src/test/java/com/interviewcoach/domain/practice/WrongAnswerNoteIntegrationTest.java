package com.interviewcoach.domain.practice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.question.domain.QuestionRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 오답 노트: 틀린 질문이 모이고, 오답만 다시 풀 수 있고, 다시 맞히면 목록에서 빠지는지 확인한다 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class WrongAnswerNoteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    @DisplayName("객관식을 틀리면 오답 노트에 올라가고, 오답 다시 풀기에서 맞히면 '다시 맞힘'으로 바뀐다")
    void wrongAnswerIsCollectedAndCanBeRetried() throws Exception {
        Cookie loginCookie = signUp("wrong_note_user");

        // 처음엔 오답이 없어서 다시 풀기를 시작할 수 없다
        mockMvc.perform(post("/api/interviews").with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"questionCount\":3,\"wrongOnly\":true}"))
                .andExpect(status().isBadRequest());

        // 1. 모의 면접에서 첫 질문(객관식)을 일부러 틀린다
        JsonNode session = startInterview(loginCookie, "{\"categories\":[\"JAVA\"],\"questionCount\":3}");
        JsonNode firstQuestion = session.get("currentQuestion");
        long wrongQuestionId = firstQuestion.get("questionId").asLong();
        answerChoice(loginCookie, session.get("sessionId").asLong(), firstQuestion, false);

        // 2. 오답 노트에 그 질문이 있다
        JsonNode note = wrongAnswerNote(loginCookie, "");
        assertThat(note.get("unresolvedCount").asInt()).isEqualTo(1);
        JsonNode wrongItem = note.get("items").get(0);
        assertThat(wrongItem.get("questionId").asLong()).isEqualTo(wrongQuestionId);
        assertThat(wrongItem.get("wrongCount").asInt()).isEqualTo(1);
        assertThat(wrongItem.get("resolved").asBoolean()).isFalse();
        assertThat(wrongItem.get("lastWrongAnswerId").asLong()).isPositive();

        // 3. 오답만 다시 풀기: 그 질문 하나만 나온다
        JsonNode retrySession = startInterview(loginCookie, "{\"questionCount\":10,\"wrongOnly\":true}");
        assertThat(retrySession.get("totalQuestionCount").asInt()).isEqualTo(1);
        JsonNode retryQuestion = retrySession.get("currentQuestion");
        assertThat(retryQuestion.get("questionId").asLong()).isEqualTo(wrongQuestionId);
        answerChoice(loginCookie, retrySession.get("sessionId").asLong(), retryQuestion, true);

        // 4. 다시 맞혔으니 기본 목록에서는 빠지고, 전체 보기에서는 '다시 맞힘'으로 남는다
        assertThat(wrongAnswerNote(loginCookie, "").get("items")).isEmpty();
        JsonNode allNote = wrongAnswerNote(loginCookie, "?includeResolved=true");
        assertThat(allNote.get("totalWrongQuestionCount").asInt()).isEqualTo(1);
        assertThat(allNote.get("items").get(0).get("resolved").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("다른 사람의 오답은 보이지 않는다")
    void wrongAnswersAreSeparatedByMember() throws Exception {
        Cookie firstMember = signUp("wrong_note_owner");
        JsonNode session = startInterview(firstMember, "{\"categories\":[\"DATABASE\"],\"questionCount\":3}");
        answerChoice(firstMember, session.get("sessionId").asLong(), session.get("currentQuestion"), false);

        Cookie otherMember = signUp("wrong_note_other");
        assertThat(wrongAnswerNote(otherMember, "?includeResolved=true").get("items")).isEmpty();
    }

    /** 보기 중 정답 또는 오답 하나를 골라 제출한다 */
    private void answerChoice(Cookie loginCookie, long sessionId, JsonNode question, boolean pickCorrect) throws Exception {
        Long correctChoiceId = transactionTemplate.execute(status ->
                questionRepository.findWithChoicesById(question.get("questionId").asLong()).orElseThrow().getCorrectChoice().getId());
        long chosenId = 0;
        for (JsonNode choice : question.get("choices")) {
            boolean isCorrect = choice.get("choiceId").asLong() == correctChoiceId;
            if (isCorrect == pickCorrect) {
                chosenId = choice.get("choiceId").asLong();
                break;
            }
        }
        mockMvc.perform(post("/api/interviews/" + sessionId + "/items/" + question.get("sequence").asInt() + "/choice")
                        .with(csrf()).cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"choiceId\":" + chosenId + "}"))
                .andExpect(status().isOk());
    }

    private JsonNode wrongAnswerNote(Cookie loginCookie, String query) throws Exception {
        String body = mockMvc.perform(get("/api/wrong-answers" + query).cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private JsonNode startInterview(Cookie loginCookie, String requestBody) throws Exception {
        String body = mockMvc.perform(post("/api/interviews").with(csrf()).cookie(loginCookie)
                        .contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().is2xxSuccessful())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private Cookie signUp(String loginId) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123!\",\"nickname\":\"오답\",\"agreePrivacy\":true}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("IC_SESSION");
    }
}
