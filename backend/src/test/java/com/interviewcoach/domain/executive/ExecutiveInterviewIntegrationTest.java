package com.interviewcoach.domain.executive;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationInput;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExecutiveInterviewClient;
import com.interviewcoach.domain.executive.infrastructure.FinalReportInput;
import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 임원 면접 흐름 검증. 실제 Claude 대신 규칙대로 답하는 가짜 면접관을 끼운다.
 * 가짜 면접관: 답변에 "30%" 가 있으면 수치 검증 꼬리 질문을, 아니면 첫 번째 후보 본 질문을 제안한다.
 * 다시 답하면(attemptNo 2 이상) 점수를 올려 준다 → 실전 점수(첫 답변)와 연습 후 점수(최고 답변)가 갈리는지 확인.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ExecutiveInterviewIntegrationTest {

    /** 가짜 면접관이 받은 입력 (프롬프트에 무엇이 들어가는지 확인용) */
    static final List<AnswerEvaluationInput> RECEIVED_INPUTS = new CopyOnWriteArrayList<>();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @TestConfiguration
    static class FakeExecutiveClientConfig {
        @Bean
        ExecutiveInterviewClient fakeExecutiveInterviewClient() {
            return new ExecutiveInterviewClient() {
                @Override
                public AnswerEvaluationOutput evaluateAnswer(AnswerEvaluationInput input, AiUsageMeter usageMeter) {
                    RECEIVED_INPUTS.add(input);
                    int competencyScore = input.attemptNo() == 1 ? 3 : 5;
                    List<AnswerEvaluationOutput.CompetencyScore> competencyScores = new ArrayList<>();
                    for (String code : input.currentCompetencies()) {
                        competencyScores.add(new AnswerEvaluationOutput.CompetencyScore(code, "답변 근거", competencyScore));
                    }
                    competencyScores.add(new AnswerEvaluationOutput.CompetencyScore("UNKNOWN_CODE", "버려져야 함", 5));
                    AnswerEvaluationOutput.NextStep next;
                    if (input.answerText().contains("30%")) {
                        next = new AnswerEvaluationOutput.NextStep("FOLLOW_UP", "VERIFY_METRIC", "",
                                "말씀하신 30% 개선은 무엇을 기준으로 측정하셨나요?", "수치 검증", List.of("EVIDENCE"));
                    } else if (input.candidateMainQuestions().isEmpty()) {
                        next = new AnswerEvaluationOutput.NextStep("END", "", "", "", "", List.of());
                    } else {
                        next = new AnswerEvaluationOutput.NextStep("NEXT_MAIN", "", input.candidateMainQuestions().get(0).id(), "", "", List.of());
                    }
                    return new AnswerEvaluationOutput(input.attemptNo() == 1 ? -10 : 150, "총평", competencyScores,
                            List.of("결론부터 말함"), List.of("본인 역할을 밝힐 것"), List.of("30% 의 근거 없음"),
                            "결론-근거-경험 순서로", "저는 [본인이 한 일]을 했습니다.",
                            input.attemptNo() == 1 ? "" : "이전보다 구체적", "의도 설명", next);
                }

                @Override
                public FinalReportOutput writeFinalReport(FinalReportInput input, AiUsageMeter usageMeter) {
                    return new FinalReportOutput("총평", "판정 이유: " + input.verdictLabel(),
                            List.of(new FinalReportOutput.CompetencyComment("EVIDENCE", "Q2 근거")),
                            List.of(new FinalReportOutput.EvidencePoint("결론이 분명", List.of(1))),
                            List.of(new FinalReportOutput.EvidencePoint("수치 근거 부족", List.of(2))),
                            List.of("발견되지 않음"), "회사 정보 부족", List.of("30% 개선"),
                            new FinalReportOutput.TurnHighlight(1, "좋음"), new FinalReportOutput.TurnHighlight(2, "보완"),
                            List.of("수치 근거 준비"), List.of("성과를 어떻게 측정했나요?"));
                }

                @Override
                public String modelName() {
                    return "fake-executive";
                }
            };
        }
    }

    @Test
    @DisplayName("즉시 피드백 모드: 답하면 바로 평가, 3번까지 다시 답하기, 꼬리 질문 한도, 본 질문 수 채우면 종료 → 종합 평가")
    void immediateModeFullFlow() throws Exception {
        Cookie loginCookie = signUp("exec_user1");

        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"positionName\":\"백엔드\",\"background\":\"연락처 010-1234-5678 / 결제 API 성능 개선 프로젝트\",\"pressureLevel\":1,\"mainQuestions\":3}");
        long interviewId = interview.get("interviewId").asLong();
        assertThat(interview.get("turns")).hasSize(1);
        assertThat(interview.get("turns").get(0).get("questionType").asText()).isEqualTo("SELF_INTRO");
        assertThat(interview.get("turns").get(0).get("intent").isNull()).as("답하기 전에는 질문 의도를 숨긴다").isTrue();
        assertThat(interview.get("canAnswer").asBoolean()).isTrue();

        // 1) 자기소개 답변 → 즉시 평가 (범위 밖 점수 -10 은 0 으로, 모르는 역량 코드는 버려짐)
        long firstTurnId = turnId(interview, 0);
        interview = answer(loginCookie, interviewId, firstTurnId, "안녕하세요, 결제 API 를 맡았던 개발자입니다.", status().isOk());
        JsonNode firstAttempt = interview.get("turns").get(0).get("attempts").get(0);
        assertThat(firstAttempt.get("score").asInt()).isZero();
        assertThat(firstAttempt.get("evaluation").get("strengths").get(0).asText()).isEqualTo("결론부터 말함");
        assertThat(firstAttempt.get("evaluation").get("competencyScores").findValuesAsText("code")).doesNotContain("UNKNOWN_CODE");
        assertThat(interview.get("turns").get(0).get("intent").isNull()).as("답한 뒤에는 의도를 보여 준다").isFalse();
        assertThat(interview.get("canRetry").asBoolean()).isTrue();
        // 배경의 전화번호는 AI 에 가기 전에 가려진다
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).context().backgroundText()).contains("[전화번호]").doesNotContain("010-1234-5678");

        // 2) 다시 답하기 2번 → 이전 답변이 비교용으로 함께 간다. 4번째는 거절
        interview = answer(loginCookie, interviewId, firstTurnId, "다시: 저는 결제 API 응답 속도를 개선했습니다.", status().isOk());
        assertThat(interview.get("turns").get(0).get("attempts").get(1).get("score").asInt()).isEqualTo(100); // 150 → 100
        assertThat(interview.get("turns").get(0).get("attempts").get(1).get("evaluation").get("comparisonWithPrevious").asText()).isEqualTo("이전보다 구체적");
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).previousAttempts()).hasSize(1);
        interview = answer(loginCookie, interviewId, firstTurnId, "세 번째 답변입니다.", status().isOk());
        assertThat(interview.get("turns").get(0).get("attempts")).hasSize(3);
        assertThat(interview.get("canRetry").asBoolean()).isFalse();
        answer(loginCookie, interviewId, firstTurnId, "네 번째", status().isConflict());

        // 3) 다음 본 질문
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns")).hasSize(2);
        assertThat(interview.get("turns").get(1).get("kind").asText()).isEqualTo("MAIN");
        assertThat(interview.get("mainQuestionsAsked").asInt()).isEqualTo(2);

        // 지난 질문에는 더 이상 답할 수 없다
        answer(loginCookie, interviewId, firstTurnId, "지난 질문", status().isConflict());

        // 4) "30%" → 꼬리 질문. 압박 강도 1 이면 꼬리 질문은 본 질문당 1개까지
        interview = answer(loginCookie, interviewId, turnId(interview, 1), "응답 시간을 30% 줄였습니다.", status().isOk());
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(2).get("kind").asText()).isEqualTo("FOLLOW_UP");
        assertThat(interview.get("turns").get(2).get("question").asText()).contains("30%");

        interview = answer(loginCookie, interviewId, turnId(interview, 2), "평균 응답 시간 기준 30% 였습니다.", status().isOk());
        interview = next(loginCookie, interviewId); // 꼬리 질문 한도 초과 → 서버가 다음 본 질문으로 바꾼다
        assertThat(interview.get("turns").get(3).get("kind").asText()).isEqualTo("MAIN");
        assertThat(interview.get("mainQuestionsAsked").asInt()).isEqualTo(3);

        // 5) 본 질문 3개를 다 했으면 더 물을 것이 없다 → 종료 준비
        interview = answer(loginCookie, interviewId, turnId(interview, 3), "오래 다니며 성장하고 싶습니다.", status().isOk());
        assertThat(interview.get("readyToFinish").asBoolean()).isTrue();
        assertThat(interview.get("canProceed").asBoolean()).isFalse();

        // 6) 종료 → 실전 점수(첫 답변: 역량 3점 = 60)와 연습 후 점수(최고 답변: 5점 = 100 이 섞임)가 다르다
        interview = finish(loginCookie, interviewId, status().isOk());
        assertThat(interview.get("status").asText()).isEqualTo("FINISHED");
        JsonNode report = interview.get("report");
        assertThat(report.get("firstAttemptScore").asInt()).isEqualTo(60);
        assertThat(report.get("bestAttemptScore").asInt()).isGreaterThan(60);
        assertThat(report.get("verdict").asText()).isEqualTo("보완 필요");
        assertThat(report.get("narrative").get("verdictReason").asText()).contains("보완 필요");
        assertThat(report.get("competencies").findValuesAsText("code")).contains("EVIDENCE");

        // 끝난 면접에는 답할 수 없다
        answer(loginCookie, interviewId, turnId(interview, 3), "늦은 답변", status().isConflict());

        String listBody = mockMvc.perform(get("/api/executive-interviews").cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode list = objectMapper.readTree(listBody);
        assertThat(list.get(0).get("firstAttemptScore").asInt()).isEqualTo(60);
    }

    @Test
    @DisplayName("실전 모드: 면접 중에는 점수·평가·의도를 숨기고 다시 답하기를 막는다. 끝나면 모두 공개")
    void afterInterviewModeHidesEvaluation() throws Exception {
        Cookie loginCookie = signUp("exec_user2");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"feedbackMode\":\"AFTER_INTERVIEW\",\"mainQuestions\":3}");
        long interviewId = interview.get("interviewId").asLong();

        interview = answer(loginCookie, interviewId, turnId(interview, 0), "자기소개입니다.", status().isOk());
        JsonNode attempt = interview.get("turns").get(0).get("attempts").get(0);
        assertThat(attempt.get("score").isNull()).isTrue();
        assertThat(attempt.get("evaluation").isNull()).isTrue();
        assertThat(interview.get("turns").get(0).get("intent").isNull()).isTrue();
        assertThat(interview.get("canRetry").asBoolean()).isFalse();
        answer(loginCookie, interviewId, turnId(interview, 0), "다시", status().isConflict());

        interview = finish(loginCookie, interviewId, status().isOk());
        assertThat(interview.get("turns").get(0).get("attempts").get(0).get("evaluation").isNull()).isFalse();
        assertThat(interview.get("turns").get(0).get("intent").isNull()).isFalse();

        // 본 질문 1개만 답하고 끝내면 점수가 있어도 합격·불합격 판정을 내리지 않는다 (리포트와 목록 모두)
        assertThat(interview.get("report").get("verdict").asText()).isEqualTo("판정 보류 (답한 본 질문이 3개 미만)");
        assertThat(interview.get("report").get("narrative").get("verdictReason").asText()).as("AI 도 보류 판정을 받아 설명한다").contains("판정 보류");
        String listBody = mockMvc.perform(get("/api/executive-interviews").cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(listBody).get(0).get("verdict").asText()).startsWith("판정 보류");
    }

    @Test
    @DisplayName("다른 사람의 면접은 볼 수도 답할 수도 없고, 답하기 전에는 다음 질문·종료가 안 된다")
    void accessAndOrderRules() throws Exception {
        Cookie owner = signUp("exec_user3");
        Cookie stranger = signUp("exec_user4");
        JsonNode interview = start(owner, "{\"companyName\":\"테스트회사\"}");
        long interviewId = interview.get("interviewId").asLong();

        mockMvc.perform(get("/api/executive-interviews/" + interviewId).cookie(stranger)).andExpect(status().isNotFound());
        answer(stranger, interviewId, turnId(interview, 0), "남의 면접", status().isNotFound());

        mockMvc.perform(post("/api/executive-interviews/" + interviewId + "/next").with(csrf()).cookie(owner))
                .andExpect(status().isConflict());
        finish(owner, interviewId, status().isBadRequest());

        // 잘못된 설정은 400
        mockMvc.perform(post("/api/executive-interviews").with(csrf()).cookie(owner).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"companyName\":\"회사\",\"mainQuestions\":20}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("내장 회사 프로필이 있는 회사는 공식 자료·후기·가설을 구분한 맥락이 프롬프트에 들어간다")
    void companyProfileContextIsUsed() throws Exception {
        Cookie loginCookie = signUp("exec_user5");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"SK하이닉스\"}");
        assertThat(interview.get("companyContextUsed").asBoolean()).isTrue();

        answer(loginCookie, interview.get("interviewId").asLong(), turnId(interview, 0), "자기소개", status().isOk());
        String companyContext = RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).context().companyContext();
        assertThat(companyContext).contains("공식 자료").contains("SK하이닉스");
    }

    @Test
    @DisplayName("임원 면접을 한 회원도 탈퇴할 수 있고, 면접·질문·답변·평가가 함께 지워진다")
    void accountDeletionRemovesExecutiveInterviews() throws Exception {
        Cookie loginCookie = signUp("exec_user6");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"케이사인\",\"background\":\"백엔드 프로젝트 3건\"}");
        long interviewId = interview.get("interviewId").asLong();
        answer(loginCookie, interviewId, turnId(interview, 0), "자기소개 답변", status().isOk());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/auth/me").with(csrf()).cookie(loginCookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"password123!\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject("select count(*) from executive_interview where id = ?", Integer.class, interviewId)).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from executive_turn where interview_id = ?", Integer.class, interviewId)).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from executive_answer a join executive_turn t on a.turn_id = t.id where t.interview_id = ?", Integer.class, interviewId)).isZero();
    }

    private long turnId(JsonNode interview, int index) {
        return interview.get("turns").get(index).get("turnId").asLong();
    }

    private JsonNode start(Cookie loginCookie, String body) throws Exception {
        String response = mockMvc.perform(post("/api/executive-interviews").with(csrf()).cookie(loginCookie)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode answer(Cookie loginCookie, long interviewId, long turnId, String answer, ResultMatcher expected) throws Exception {
        String response = mockMvc.perform(post("/api/executive-interviews/" + interviewId + "/turns/" + turnId + "/answers").with(csrf())
                        .cookie(loginCookie).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of("answer", answer))))
                .andExpect(expected).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode next(Cookie loginCookie, long interviewId) throws Exception {
        String response = mockMvc.perform(post("/api/executive-interviews/" + interviewId + "/next").with(csrf()).cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private JsonNode finish(Cookie loginCookie, long interviewId, ResultMatcher expected) throws Exception {
        String response = mockMvc.perform(post("/api/executive-interviews/" + interviewId + "/finish").with(csrf()).cookie(loginCookie))
                .andExpect(expected).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }

    private Cookie signUp(String loginId) throws Exception {
        return mockMvc.perform(post("/api/auth/signup").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .header("CF-Connecting-IP", "10.78.0." + Math.abs(loginId.hashCode() % 250))
                        .content("{\"loginId\":\"" + loginId + "\",\"password\":\"password123!\",\"nickname\":\"임원\",\"agreePrivacy\":true}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("IC_SESSION");
    }
}
