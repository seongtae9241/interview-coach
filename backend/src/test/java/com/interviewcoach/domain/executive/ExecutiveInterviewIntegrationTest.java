package com.interviewcoach.domain.executive;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationInput;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExampleCheckOutput;
import com.interviewcoach.domain.executive.infrastructure.ExecutivePrompts;
import com.interviewcoach.domain.executive.infrastructure.ExecutiveInterviewClient;
import com.interviewcoach.domain.executive.infrastructure.FinalReportInput;
import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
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
 * 가짜 면접관({@link FakeInterviewer})은 답변 속 표시로 상황(좋은 답, 과장된 수치, 역할 불명, 책임 회피, 모순, 입증, 반복 회피 등)을 흉내 낸다.
 * 서버 규칙이 꼬리 질문의 필요성·반복 한도·공격적 문장을 거르고, 평가 근거로 면접을 끝내는지 확인한다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ExecutiveInterviewIntegrationTest {

    /** 가짜 면접관이 받은 입력 (프롬프트에 무엇이 들어가는지 확인용) */
    static final List<AnswerEvaluationInput> RECEIVED_INPUTS = new CopyOnWriteArrayList<>();
    static final List<FinalReportInput> RECEIVED_REPORT_INPUTS = new CopyOnWriteArrayList<>();
    static final List<String> RECEIVED_EXAMPLE_CHECKS = new CopyOnWriteArrayList<>();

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
                    return FakeInterviewer.evaluate(input);
                }

                @Override
                public ExampleCheckOutput checkExample(AnswerEvaluationInput input, AnswerEvaluationOutput evaluation, AiUsageMeter usageMeter) {
                    RECEIVED_EXAMPLE_CHECKS.add(evaluation.improvedAnswerExample());
                    return FakeInterviewer.check(evaluation.improvedAnswerExample());
                }

                @Override
                public FinalReportOutput writeFinalReport(FinalReportInput input, AiUsageMeter usageMeter) {
                    RECEIVED_REPORT_INPUTS.add(input);
                    return new FinalReportOutput("총평", "판정 이유: " + input.verdictLabel(),
                            List.of(new FinalReportOutput.CompetencyComment("EVIDENCE", "Q2 근거")),
                            List.of(new FinalReportOutput.EvidencePoint("결론이 분명", List.of(1))),
                            List.of(new FinalReportOutput.EvidencePoint("수치 근거 부족", List.of(2))),
                            List.of("발견되지 않음"), "회사 정보 부족", List.of("30% 개선"),
                            new FinalReportOutput.TurnHighlight(1, "좋음"), new FinalReportOutput.TurnHighlight(2, "보완"),
                            List.of("수치 근거 준비"), List.of("성과를 어떻게 측정했나요?"),
                            List.of(new FinalReportOutput.TopicVerification(2, "수치만 있음", "측정 기준이 없어서", "기준을 설명함", "본인이 측정", "일관됨", "올라감")),
                            "꼬리 질문에서 수치를 입증함", List.of(), List.of());
                }

                @Override
                public String modelName() {
                    return "fake-executive";
                }
            };
        }
    }

    /**
     * 규칙대로 답하는 가짜 면접관. 답변 속 표시로 상황을 고른다.
     * <ul>
     *   <li>"30%" — 근거 없는 수치 → 수치 검증 꼬리 질문 (의문 metric_baseline, HIGH)</li>
     *   <li>"[입증]" — 꼬리 질문에 구체적으로 답함 → metric_baseline VERIFIED, 주제 결론 EVIDENCE 5</li>
     *   <li>"[회피]" — 같은 의문에 또 불충분 → 같은 의문을 또 묻겠다고 제안 (서버가 두 번에서 막아야 함), 주제 결론 EVIDENCE 2</li>
     *   <li>"[역할불명]" / "[남탓]" / "[모순]" — 각각 본인 역할 / 책임 / 일관성 확인 꼬리 질문</li>
     *   <li>"[사소]" — 중요도 LOW 의문으로 꼬리 질문 제안 (서버가 막아야 함)</li>
     *   <li>"[공격]" — 공격적인 말로 꼬리 질문 제안 (서버가 막아야 함)</li>
     *   <li>"[충분_꼬리]" — 충분하다고 해 놓고 꼬리 질문 제안 (서버가 막아야 함)</li>
     *   <li>"[거의]" — 끝내도 된다고 하지만 근거 없는 영역이 많음 (서버가 계속 묻게 해야 함)</li>
     *   <li>"[끝]" — 모든 영역 근거 확보, 끝내기 제안</li>
     *   <li>그 밖 — 충분한 답, 다음 본 질문</li>
     * </ul>
     * 다시 답하면(attemptNo 2 이상) 역량 점수를 5점으로 올려 준다.
     */
    static final class FakeInterviewer {
        static AnswerEvaluationOutput evaluate(AnswerEvaluationInput input) {
            String text = input.answerText();
            int competencyScore = input.attemptNo() == 1 ? 3 : 5;
            List<AnswerEvaluationOutput.CompetencyScore> competencyScores = new ArrayList<>();
            for (String code : input.currentCompetencies()) {
                competencyScores.add(new AnswerEvaluationOutput.CompetencyScore(code, "답변 근거", competencyScore));
            }
            competencyScores.add(new AnswerEvaluationOutput.CompetencyScore("UNKNOWN_CODE", "버려져야 함", 5));
            List<AnswerEvaluationOutput.TopicCompetency> topic = new ArrayList<>();
            for (String code : input.currentCompetencies()) {
                topic.add(new AnswerEvaluationOutput.TopicCompetency(code, "주제 결론", competencyScore));
            }

            String state = "SUFFICIENT";
            List<AnswerEvaluationOutput.Issue> open = List.of();
            List<AnswerEvaluationOutput.ResolvedIssue> resolved = List.of();
            String followUp = null;
            String target = "";
            if (text.contains("30%")) {
                state = "UNVERIFIED_CLAIM";
                open = List.of(issue("metric_baseline", "RESULT", "HIGH", "30% 의 측정 기준이 없음"));
                followUp = "말씀하신 30% 개선은 무엇을 기준으로 측정하셨나요?";
                target = "metric_baseline";
                topic = List.of(new AnswerEvaluationOutput.TopicCompetency("EVIDENCE", "수치만 있음", 3));
            } else if (text.contains("[회피]")) {
                state = "REPEATEDLY_INSUFFICIENT";
                open = List.of(issue("Metric_Baseline ", "RESULT", "HIGH", "여전히 기준이 없음"));
                followUp = "측정 기준을 한 가지만 말씀해 주시겠어요?";
                target = "metric_baseline";
                topic = List.of(new AnswerEvaluationOutput.TopicCompetency("EVIDENCE", "그럴듯했지만 입증 못 함", 2));
            } else if (text.contains("[입증]")) {
                resolved = List.of(new AnswerEvaluationOutput.ResolvedIssue("metric_baseline", "VERIFIED", "평균 응답 시간 800ms → 560ms, APM 으로 측정"));
                topic = List.of(new AnswerEvaluationOutput.TopicCompetency("EVIDENCE", "꼬리 질문에서 측정 방법을 입증", 5));
            } else if (text.contains("[역할불명]")) {
                state = "ROLE_UNCLEAR";
                open = List.of(issue("own_role", "ROLE", "HIGH", "'우리 팀이'만 있고 본인 역할이 없음"));
                followUp = "그중 본인이 직접 맡은 일은 무엇이었나요?";
                target = "own_role";
            } else if (text.contains("[남탓]")) {
                state = "PARTIAL_EVIDENCE";
                open = List.of(issue("blame", "RESPONSIBILITY", "HIGH", "실패 원인을 다른 팀에만 돌림"));
                followUp = "그 상황에서 본인이 다르게 할 수 있었던 부분은 무엇이었을까요?";
                target = "blame";
            } else if (text.contains("[모순]")) {
                state = "CONTRADICTION";
                open = List.of(issue("team_size", "CONSISTENCY", "HIGH", "Q1 에서는 혼자, 지금은 팀장이 결정"));
                followUp = "앞서 Q1에서는 혼자 맡았다고 하셨는데, 어떻게 된 건지 설명해 주시겠어요?";
                target = "team_size";
            } else if (text.contains("[사소]")) {
                state = "PARTIAL_EVIDENCE";
                open = List.of(issue("tool_version", "FACT", "LOW", "쓴 도구 버전을 말하지 않음"));
                followUp = "그때 쓴 라이브러리 버전은 무엇이었나요?";
                target = "tool_version";
            } else if (text.contains("[공격]")) {
                state = "UNVERIFIED_CLAIM";
                open = List.of(issue("claim", "FACT", "HIGH", "주장 확인 안 됨"));
                followUp = "솔직히 거짓말 같은데요, 정말 하신 게 맞나요?";
                target = "claim";
            } else if (text.contains("[충분_꼬리]")) {
                followUp = "조금 더 말씀해 주시겠어요?";
            }

            boolean ready = text.contains("[끝]") || text.contains("[거의]") || input.closingQuestion();
            List<AnswerEvaluationOutput.AreaStatus> areas = new ArrayList<>();
            for (String area : AREAS) {
                boolean known = text.contains("[끝]") || input.closingQuestion() || areas.size() < 3;
                areas.add(new AnswerEvaluationOutput.AreaStatus(area, known ? "VERIFIED" : "NOT_YET", known ? 4 : 0, known ? "Q1" : ""));
            }
            areas.add(new AnswerEvaluationOutput.AreaStatus("NOT_AN_AREA", "VERIFIED", 9, "버려져야 함"));

            AnswerEvaluationOutput.NextStep next;
            if (followUp != null) {
                next = new AnswerEvaluationOutput.NextStep("FOLLOW_UP", "VERIFY_METRIC", target, "", "", followUp, "검증", List.of("EVIDENCE"));
            } else if (ready || input.candidateMainQuestions().isEmpty()) {
                next = new AnswerEvaluationOutput.NextStep("END", "", "", "", "", "", "", List.of());
            } else {
                next = new AnswerEvaluationOutput.NextStep("NEXT_MAIN", "", "", input.candidateMainQuestions().get(0).id(), "MOTIVATION", "", "", List.of());
            }
            AnswerEvaluationOutput.Rubric rubric = input.establishedRubric() != null ? input.establishedRubric()
                    : new AnswerEvaluationOutput.Rubric("핵심 의도", List.of(new AnswerEvaluationOutput.Criterion("Core_Reason ", "핵심 이유", "met", "근거")),
                    List.of(), List.of("기술 구현 상세"), List.of("장기 근속 근거"));
            String example = text.contains("[예시없음]") ? "" : text.contains("[예시과장]") ? EXAMPLE_FABRICATED
                    : text.contains("[예시약함]") ? EXAMPLE_WEAK : EXAMPLE;
            return new AnswerEvaluationOutput(rubric, input.attemptNo() == 1 ? -10 : 150, "총평", competencyScores,
                    List.of("결론부터 말함"), List.of("본인 역할을 밝힐 것"), List.of("입사 후 역할을 더 구체적으로"), List.of("30% 의 근거 없음"),
                    "결론-근거-경험 순서로", example,
                    new AnswerEvaluationOutput.ExampleSelfCheck(140, List.of("결제 API 담당 — 배경"), List.of("응답 시간은 어떻게 측정했나요?"), "핵심 충족"),
                    input.attemptNo() == 1 ? "" : "이전보다 구체적", "의도 설명",
                    new AnswerEvaluationOutput.Verification(state, resolved, open, topic, "이유"),
                    new AnswerEvaluationOutput.InterviewAssessment(areas, ready, ready ? "근거 충분" : "아직 부족"),
                    next);
        }

        static final String EXAMPLE = "결론부터 말씀드리면 저는 결제 API 를 맡아 응답 속도를 개선한 개발자입니다.";
        static final String EXAMPLE_FABRICATED = "저는 결제 시스템 전체를 혼자 설계해 매출을 두 배로 올렸습니다.";
        static final String EXAMPLE_WEAK = "열심히 하겠습니다.";

        /** 추천 답변 검증: 지어낸 예시는 unsupportedFacts, 약한 예시는 낮은 점수 */
        static ExampleCheckOutput check(String example) {
            if (EXAMPLE_FABRICATED.equals(example)) {
                return new ExampleCheckOutput(List.of(), List.of(), List.of("매출 두 배는 지원자가 말한 적 없음"), 90, "지어낸 성과");
            }
            if (EXAMPLE_WEAK.equals(example)) {
                return new ExampleCheckOutput(List.of(), List.of("핵심 이유 없음"), List.of(), 10, "핵심 없음");
            }
            return new ExampleCheckOutput(List.of(), List.of(), List.of(), 84, "핵심 충족");
        }

        private static AnswerEvaluationOutput.Issue issue(String id, String stage, String importance, String description) {
            return new AnswerEvaluationOutput.Issue(id, stage, importance, description);
        }

        static final List<String> AREAS = List.of("JOB_UNDERSTANDING", "PROBLEM_SOLVING", "CREDIBILITY", "CONTRIBUTION", "RESPONSIBILITY",
                "COLLABORATION", "VALUES_FIT", "MOTIVATION", "GROWTH_LEADERSHIP", "CONSISTENCY");
    }

    @BeforeEach
    void clearRecordedInputs() {
        RECEIVED_INPUTS.clear();
        RECEIVED_REPORT_INPUTS.clear();
        RECEIVED_EXAMPLE_CHECKS.clear();
    }

    @Test
    @DisplayName("추천 답변: 질문 DB 기준으로 기준표를 만들고, 같은 기준표로 다시 채점해 통과한 것만 보여 준다. 그대로 다시 답하면 같은 기준표와 검증 점수가 함께 간다")
    void recommendedAnswerIsVerifiedAndGradedConsistently() throws Exception {
        Cookie loginCookie = signUp("exec_user10");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"background\":\"결제 API 담당\"}");
        long interviewId = interview.get("interviewId").asLong();
        long turnId = turnId(interview, 0);

        interview = answer(loginCookie, interviewId, turnId, "저는 결제 API 개발자입니다.", status().isOk());
        AnswerEvaluationInput firstInput = RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1);
        assertThat(firstInput.questionGuide()).as("본 질문은 질문 DB 의 기대 요소가 기준표 바탕으로 간다").isNotNull();
        assertThat(firstInput.questionGuide().expectedElements()).isNotEmpty();
        assertThat(firstInput.establishedRubric()).isNull();
        assertThat(RECEIVED_EXAMPLE_CHECKS).containsExactly(FakeInterviewer.EXAMPLE);

        JsonNode evaluation = interview.get("turns").get(0).get("attempts").get(0).get("evaluation");
        assertThat(evaluation.get("improvedAnswerExample").asText()).isEqualTo(FakeInterviewer.EXAMPLE);
        assertThat(evaluation.get("example").get("verifiedScore").asInt()).isEqualTo(84);
        assertThat(evaluation.get("example").get("expectedScore").asInt()).as("범위 밖 예상 점수는 100 으로").isEqualTo(100);
        assertThat(evaluation.get("example").get("hiddenReason").isNull()).isTrue();
        assertThat(evaluation.get("rubric").get("core").get(0).get("status").asText()).isEqualTo("MET");
        assertThat(evaluation.get("optionalImprovements").get(0).asText()).contains("입사 후 역할");

        // 추천 답변을 띄어쓰기만 바꿔 그대로 다시 답함 → 처음 기준표, 추천 당시 예상·검증 점수, "그대로 썼음" 표시가 함께 간다
        answer(loginCookie, interviewId, turnId, FakeInterviewer.EXAMPLE.replace(" ", "  ") + " ", status().isOk());
        AnswerEvaluationInput retryInput = RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1);
        assertThat(retryInput.establishedRubric()).isNotNull();
        assertThat(retryInput.establishedRubric().core().get(0).id()).isEqualTo("core_reason");
        assertThat(retryInput.previousExample().answerMatches()).isTrue();
        assertThat(retryInput.previousExample().verifiedScore()).isEqualTo(84);
        assertThat(ExecutivePrompts.evaluationMessage(retryInput)).contains("<established_rubric>").contains("그대로 쓴 것").contains("84점");

        // 두 번째 답(100점)에 대한 추천 답변은 다시 채점해 84점이라 숨겼다 → 세 번째 답에는 추천 답변이 넘어가지 않는다
        answer(loginCookie, interviewId, turnId, "제 말로 다시: 결제 쪽 문의를 직접 받아 고쳤습니다.", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).previousExample()).isNull();
    }

    @Test
    @DisplayName("추천 답변에 지어낸 사실이 있거나 다시 채점한 점수가 지금 답보다 낮으면 보여 주지 않고, 대신 필요한 정보를 묻는다")
    void unverifiedRecommendedAnswerIsHidden() throws Exception {
        Cookie loginCookie = signUp("exec_user11");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\"}");
        long interviewId = interview.get("interviewId").asLong();

        interview = answer(loginCookie, interviewId, turnId(interview, 0), "[예시과장] 저는 결제 API 개발자입니다.", status().isOk());
        JsonNode evaluation = interview.get("turns").get(0).get("attempts").get(0).get("evaluation");
        assertThat(evaluation.get("improvedAnswerExample").isNull()).isTrue();
        assertThat(evaluation.get("example").get("hiddenReason").asText()).contains("말하지 않은 사실");
        assertThat(evaluation.get("example").get("missingInfoQuestions").get(0).asText()).contains("측정");

        interview = answer(loginCookie, interviewId, turnId(interview, 0), "[예시약함] 다시 답합니다.", status().isOk());
        evaluation = interview.get("turns").get(0).get("attempts").get(1).get("evaluation");
        assertThat(evaluation.get("improvedAnswerExample").isNull()).isTrue();
        assertThat(evaluation.get("example").get("hiddenReason").asText()).contains("낫지 않아");
        // 숨긴 추천 답변은 지원자가 쓸 수 없었으므로 다음 답변에 "추천 답변"으로 넘기지 않는다
        answer(loginCookie, interviewId, turnId(interview, 0), "[예시없음] 세 번째", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).previousExample()).isNull();
        assertThat(RECEIVED_EXAMPLE_CHECKS).as("추천 답변이 없으면 검증 호출도 없다").hasSize(2);
    }

    @Test
    @DisplayName("즉시 피드백 모드: 답하면 바로 평가, 3번까지 다시 답하기, 수치 검증 꼬리 질문 → 입증하면 점수 반영, 면접관이 끝낼 때까지 질문 수 제한 없음")
    void immediateModeFullFlow() throws Exception {
        Cookie loginCookie = signUp("exec_user1");

        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"positionName\":\"백엔드\",\"background\":\"연락처 010-1234-5678 / 결제 API 성능 개선 프로젝트\",\"pressureLevel\":1}");
        long interviewId = interview.get("interviewId").asLong();
        assertThat(interview.get("turns")).hasSize(1);
        assertThat(interview.get("turns").get(0).get("questionType").asText()).isEqualTo("SELF_INTRO");
        assertThat(interview.get("turns").get(0).get("intent").isNull()).as("답하기 전에는 질문 의도를 숨긴다").isTrue();
        assertThat(interview.get("canAnswer").asBoolean()).isTrue();
        assertThat(interview.get("progress").get("areasTotal").asInt()).isEqualTo(10);
        assertThat(interview.get("progress").get("areasAssessed").asInt()).isZero();

        // 1) 자기소개 답변 → 즉시 평가 (범위 밖 점수 -10 은 0 으로, 모르는 역량 코드·영역 코드는 버려짐)
        long firstTurnId = turnId(interview, 0);
        interview = answer(loginCookie, interviewId, firstTurnId, "안녕하세요, 결제 API 를 맡았던 개발자입니다.", status().isOk());
        JsonNode firstAttempt = interview.get("turns").get(0).get("attempts").get(0);
        assertThat(firstAttempt.get("score").asInt()).isZero();
        assertThat(firstAttempt.get("evaluation").get("strengths").get(0).asText()).isEqualTo("결론부터 말함");
        assertThat(firstAttempt.get("evaluation").get("competencyScores").findValuesAsText("code")).doesNotContain("UNKNOWN_CODE");
        assertThat(interview.get("turns").get(0).get("intent").isNull()).as("답한 뒤에는 의도를 보여 준다").isFalse();
        assertThat(interview.get("canRetry").asBoolean()).isTrue();
        assertThat(interview.get("progress").get("areasAssessed").asInt()).as("모르는 영역 코드는 세지 않는다").isEqualTo(3);
        // 배경의 전화번호는 AI 에 가기 전에 가려진다
        AnswerEvaluationInput firstInput = RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1);
        assertThat(firstInput.context().backgroundText()).contains("[전화번호]").doesNotContain("010-1234-5678");
        assertThat(firstInput.previousAssessment()).as("첫 답변에는 이전 평가 지도가 없다").isNull();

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

        // 지난 질문에는 더 이상 답할 수 없다
        answer(loginCookie, interviewId, firstTurnId, "지난 질문", status().isConflict());

        // 4) "30%" (근거 없는 수치) → 그 수치를 짚는 꼬리 질문. 압박 강도 1 이어도 필요한 검증은 한다
        interview = answer(loginCookie, interviewId, turnId(interview, 1), "응답 시간을 30% 줄였습니다.", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).previousAssessment()).as("앞 답변의 평가 지도를 이어받는다").isNotNull();
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(2).get("kind").asText()).isEqualTo("FOLLOW_UP");
        assertThat(interview.get("turns").get(2).get("question").asText()).contains("30%");

        // 5) 꼬리 질문에 구체적으로 답함 → 장부에 "지금 확인하려는 의문"이 함께 가고, 풀린 의문이 화면에 보인다
        interview = answer(loginCookie, interviewId, turnId(interview, 2), "[입증] 평균 응답 시간 800ms 에서 560ms, APM 으로 측정했습니다.", status().isOk());
        AnswerEvaluationInput followUpInput = RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1);
        assertThat(followUpInput.topic().currentTargetIssueId()).isEqualTo("metric_baseline");
        assertThat(followUpInput.topic().openIssues()).extracting(open -> open.issue().id()).containsExactly("metric_baseline");
        assertThat(followUpInput.topic().openIssues().get(0).timesAsked()).isEqualTo(1);
        JsonNode verified = interview.get("turns").get(2).get("attempts").get(0).get("evaluation").get("verifiedPoints");
        assertThat(verified.get(0).get("outcome").asText()).isEqualTo("VERIFIED");

        // 충분히 확인됐으니 다음 본 질문
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(3).get("kind").asText()).isEqualTo("MAIN");

        // 6) 면접관이 "끝내도 된다"고 해도 근거 없는 영역이 많으면 서버가 계속 묻는다 (질문 수가 아니라 평가 근거로 끝낸다)
        interview = answer(loginCookie, interviewId, turnId(interview, 3), "[거의] 오래 다니며 성장하고 싶습니다.", status().isOk());
        assertThat(interview.get("readyToFinish").asBoolean()).isFalse();
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(4).get("kind").asText()).isEqualTo("MAIN");
        assertThat(interview.get("turns").get(4).get("questionType").asText()).isNotEqualTo("CLOSING");

        // 7) 모든 영역의 근거가 모이면 → 끝내기 전에 마무리 질문 → 답하면 종료 준비
        interview = answer(loginCookie, interviewId, turnId(interview, 4), "[끝] 팀과 함께 성장하겠습니다.", status().isOk());
        assertThat(interview.get("readyToFinish").asBoolean()).as("마무리 질문이 아직 남았다").isFalse();
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(5).get("questionType").asText()).isEqualTo("CLOSING");
        interview = answer(loginCookie, interviewId, turnId(interview, 5), "감사합니다.", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).closingQuestion()).isTrue();
        assertThat(interview.get("readyToFinish").asBoolean()).isTrue();
        assertThat(interview.get("canProceed").asBoolean()).isFalse();

        // 8) 종료 → 수치 주제는 꼬리 질문에서 입증한 결론(EVIDENCE 5 = 100)으로 계산된다. 평가를 마치고 끝났으니 판정이 나온다
        interview = finish(loginCookie, interviewId, status().isOk());
        assertThat(interview.get("status").asText()).isEqualTo("FINISHED");
        JsonNode report = interview.get("report");
        JsonNode evidence = findByCode(report.get("competencies"), "EVIDENCE");
        assertThat(evidence.get("firstAttemptScore").asInt()).as("첫 답(3점)보다 입증 후 결론(5점)이 반영").isGreaterThan(60);
        assertThat(report.get("verdict").asText()).doesNotStartWith("판정 보류");
        assertThat(report.get("concluded").asBoolean()).isTrue();
        assertThat(report.get("areas")).hasSize(10);
        assertThat(report.get("areas").get(0).get("name").asText()).isNotBlank();
        assertThat(report.get("narrative").get("topicVerifications").get(0).get("mainSequenceNo").asInt()).isEqualTo(2);
        FinalReportInput reportInput = RECEIVED_REPORT_INPUTS.get(RECEIVED_REPORT_INPUTS.size() - 1);
        FinalReportInput.TopicSummary metricTopic = reportInput.topics().stream().filter(topic -> topic.mainSequenceNo() == 2).findFirst().orElseThrow();
        assertThat(metricTopic.followUpsAsked()).isEqualTo(1);
        assertThat(metricTopic.resolved()).extracting(AnswerEvaluationOutput.ResolvedIssue::outcome).containsExactly("VERIFIED");
        assertThat(metricTopic.unresolved()).isEmpty();

        // 끝난 면접에는 답할 수 없다
        answer(loginCookie, interviewId, turnId(interview, 5), "늦은 답변", status().isConflict());

        String listBody = mockMvc.perform(get("/api/executive-interviews").cookie(loginCookie))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode list = objectMapper.readTree(listBody);
        assertThat(list.get(0).get("firstAttemptScore").asInt()).isEqualTo(report.get("firstAttemptScore").asInt());
    }

    @Test
    @DisplayName("같은 의문은 두 번까지만 묻고, 계속 회피하면 확인 불가로 남기고 넘어간다. 그럴듯했지만 입증 못 한 주제는 점수가 내려간다")
    void repeatedFailureStopsAfterTwoAsks() throws Exception {
        Cookie loginCookie = signUp("exec_user7");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"pressureLevel\":3}");
        long interviewId = interview.get("interviewId").asLong();
        interview = answer(loginCookie, interviewId, turnId(interview, 0), "자기소개입니다.", status().isOk());
        interview = next(loginCookie, interviewId);

        interview = answer(loginCookie, interviewId, turnId(interview, 1), "매출을 30% 올렸습니다.", status().isOk());
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(2).get("kind").asText()).isEqualTo("FOLLOW_UP"); // 1번째 물음

        interview = answer(loginCookie, interviewId, turnId(interview, 2), "[회피] 그냥 많이 올랐습니다.", status().isOk());
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(3).get("kind").asText()).as("두 번째는 더 직접적으로 묻는다").isEqualTo("FOLLOW_UP");

        interview = answer(loginCookie, interviewId, turnId(interview, 3), "[회피] 아무튼 성과가 좋았습니다.", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).topic().openIssues().get(0).timesAsked()).isEqualTo(2);
        interview = next(loginCookie, interviewId);
        assertThat(interview.get("turns").get(4).get("kind").asText()).as("세 번째 같은 질문은 하지 않는다").isEqualTo("MAIN");

        // 다음 주제를 평가할 때 앞 주제에서 확인 안 된 점이 교차 검증용으로 함께 간다
        interview = answer(loginCookie, interviewId, turnId(interview, 4), "협업 경험입니다.", status().isOk());
        assertThat(RECEIVED_INPUTS.get(RECEIVED_INPUTS.size() - 1).earlierTopicFindings())
                .anySatisfy(finding -> assertThat(finding).contains("Q2").contains("2번 물음"));
        interview = next(loginCookie, interviewId);
        interview = answer(loginCookie, interviewId, turnId(interview, 5), "[끝] 마지막 본 질문 답변", status().isOk());
        interview = next(loginCookie, interviewId);
        interview = answer(loginCookie, interviewId, turnId(interview, 6), "감사합니다.", status().isOk());

        interview = finish(loginCookie, interviewId, status().isOk());
        JsonNode evidence = findByCode(interview.get("report").get("competencies"), "EVIDENCE");
        assertThat(evidence.get("firstAttemptScore").asInt()).as("수치 주제는 입증 못 한 결론(2점 = 40)이 들어간다").isLessThan(60);
        FinalReportInput reportInput = RECEIVED_REPORT_INPUTS.get(RECEIVED_REPORT_INPUTS.size() - 1);
        FinalReportInput.TopicSummary metricTopic = reportInput.topics().stream().filter(topic -> topic.mainSequenceNo() == 2).findFirst().orElseThrow();
        assertThat(metricTopic.unresolved()).singleElement().asString().contains("2번 물음");
        assertThat(metricTopic.finalState()).isEqualTo("REPEATEDLY_INSUFFICIENT");
    }

    @Test
    @DisplayName("꼬리 질문은 필요할 때만: 충분한 답·사소한 의문·공격적인 문장은 막고, 역할 불명·책임 회피·모순은 그 문제를 짚어 묻는다")
    void followUpOnlyWhenNeeded() throws Exception {
        Cookie loginCookie = signUp("exec_user8");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"pressureLevel\":2}");
        long interviewId = interview.get("interviewId").asLong();
        interview = answer(loginCookie, interviewId, turnId(interview, 0), "자기소개입니다.", status().isOk());
        interview = next(loginCookie, interviewId);

        int index = 1;
        for (String blocked : List.of("[충분_꼬리] 구체적으로 다 말했습니다.", "[사소] 라이브러리로 해결했습니다.", "[공격] 제가 다 했습니다.")) {
            interview = answer(loginCookie, interviewId, turnId(interview, index), blocked, status().isOk());
            interview = next(loginCookie, interviewId);
            assertThat(interview.get("turns").get(index + 1).get("kind").asText()).as(blocked).isEqualTo("MAIN");
            index++;
        }
        for (String probing : List.of("[역할불명] 우리 팀이 해냈습니다.", "[남탓] 다른 팀 때문에 실패했습니다.", "[모순] 팀장님이 정하셨습니다.")) {
            interview = answer(loginCookie, interviewId, turnId(interview, index), probing, status().isOk());
            interview = next(loginCookie, interviewId);
            JsonNode followUp = interview.get("turns").get(index + 1);
            assertThat(followUp.get("kind").asText()).as(probing).isEqualTo("FOLLOW_UP");
            assertThat(followUp.get("question").asText()).doesNotContain("거짓말");
            // 꼬리 질문에 바로 답하고 다음 주제로
            interview = answer(loginCookie, interviewId, turnId(interview, index + 1), "그 부분은 이렇게 설명드리겠습니다.", status().isOk());
            interview = next(loginCookie, interviewId);
            assertThat(interview.get("turns").get(index + 2).get("kind").asText()).isEqualTo("MAIN");
            index += 2;
        }
    }

    @Test
    @DisplayName("면접관이 평가를 마치기 전에 끝내면 점수는 주되 판정은 보류한다")
    void finishingBeforeConclusionWithholdsVerdict() throws Exception {
        Cookie loginCookie = signUp("exec_user9");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\"}");
        long interviewId = interview.get("interviewId").asLong();
        for (int index = 0; index < 4; index++) {
            interview = answer(loginCookie, interviewId, turnId(interview, index), "충분한 답변 " + index, status().isOk());
            interview = next(loginCookie, interviewId);
        }
        interview = finish(loginCookie, interviewId, status().isOk());
        assertThat(interview.get("report").get("verdict").asText()).isEqualTo("판정 보류 (면접관이 평가를 마치기 전에 종료)");
        assertThat(interview.get("report").get("concluded").asBoolean()).isFalse();
        assertThat(RECEIVED_REPORT_INPUTS.get(RECEIVED_REPORT_INPUTS.size() - 1).concluded()).isFalse();
    }

    @Test
    @DisplayName("실전 모드: 면접 중에는 점수·평가·의도를 숨기고 다시 답하기를 막는다. 끝나면 모두 공개")
    void afterInterviewModeHidesEvaluation() throws Exception {
        Cookie loginCookie = signUp("exec_user2");
        JsonNode interview = start(loginCookie, "{\"companyName\":\"테스트회사\",\"feedbackMode\":\"AFTER_INTERVIEW\"}");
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
                        .content("{\"companyName\":\"회사\",\"pressureLevel\":9}"))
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

    private static JsonNode findByCode(JsonNode items, String code) {
        for (JsonNode item : items) {
            if (code.equals(item.get("code").asText())) {
                return item;
            }
        }
        throw new AssertionError(code + " 없음");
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
