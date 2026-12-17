package com.interviewcoach.domain.executive;

import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationInput;
import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.infrastructure.ExecutivePrompts;
import com.interviewcoach.domain.executive.infrastructure.InterviewContext;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 내장 지식(평가 기준표·회사 프로필)이 AI 에게 넘어가는 형태를 확인한다. 스프링 없이 JSON 만 읽는다 */
class ExecutiveKnowledgePromptTest {

    private final ExecutiveKnowledgeBase knowledgeBase = new ExecutiveKnowledgeBase();

    @Test
    @DisplayName("OPM 행동 수준은 역량 아래에 L1~L5 로 들어가고, 점수로 환산하지 말라는 주의가 같이 붙는다")
    void behaviorReferencesComeWithCaveat() {
        String block = ExecutivePrompts.knowledgeBlock(knowledgeBase);

        assertThat(block).contains("행동 수준 참고 — OPM Leadership Proficiency Accountability");
        assertThat(block).contains("L5 역할을 정의해 조직의 책임 문화를 만들고");
        assertThat(block).contains("행동 수준 참고 — OPM Leadership Proficiency Integrity/Honesty");
        assertThat(block).contains("점수로 환산하지 않는다");
        assertThat(block).contains("outstanding");
    }

    @Test
    @DisplayName("공식 원문으로 바꾼 회사 프로필은 2차 인용 대신 공식 인재상을 갖는다")
    void officialProfilesReplaceSnippets() {
        var samsung = knowledgeBase.findCompanyProfile("삼성전자 DX").orElseThrow();
        assertThat(samsung.officialFacts()).anySatisfy(fact -> {
            assertThat(fact.fact()).contains("인재상 3가지");
            assertThat(fact.sourceIds()).contains("S-off-samsung-dx-talent");
        });
        assertThat(samsung.officialFacts()).noneSatisfy(fact -> assertThat(fact.sourceIds()).contains("S-jp-sec-talent"));

        var lg = knowledgeBase.findCompanyProfile("LG전자").orElseThrow();
        assertThat(lg.officialFacts()).anySatisfy(fact -> assertThat(fact.fact()).contains("팀워크를 이루며 자율적이고 창의적으로"));
    }

    @Test
    @DisplayName("말로 한 답변이면 맞춤법·문장부호를 감점하지 말라는 안내가 붙고, 글로 쓴 답변에는 붙지 않는다")
    void spokenAnswerNoteOnlyForVoice() {
        assertThat(ExecutivePrompts.evaluationMessage(input(true))).contains("<answer_input>").contains("감점하지 마세요");
        assertThat(ExecutivePrompts.evaluationMessage(input(false))).doesNotContain("<answer_input>");
    }

    @Test
    @DisplayName("면접관 지침에 검증 방법·10개 평가 영역·끝내기 조건이 들어가고, 질문 개수 한도는 없다")
    void knowledgeBlockHasVerificationMethodAndAreas() {
        String block = ExecutivePrompts.knowledgeBlock(knowledgeBase);
        assertThat(block).contains("<verification_method>").contains("인신공격").contains("최대 두 번")
                .contains("꼬리 질문에서 구체적으로 입증하면 점수를 올린다");
        assertThat(block).contains("<evaluation_areas>").contains("CONSISTENCY").contains("MOTIVATION").contains("GROWTH_LEADERSHIP");
        assertThat(block).contains("readyToConclude").doesNotContain("남은 본 질문 수가 0");
        // 임원 면접은 직무 면접 설명의 반복이 아니다: 자기소개에서 구현 상세를 요구하지 않는다
        assertThat(block).contains("<executive_depth>").contains("구현 상세·기술 스택·수치가 없다고 감점하지 않고")
                .contains("기술 구현 디테일을 더 넣으라고 조언하지 않는다");
        // 채점과 추천이 같은 기준표에서 나오고, 보조 요소 부재로 구간을 내리지 않는다
        assertThat(block).contains("<answer_scoring_method>").contains("supporting 이 빠진 것만으로는 구간을 내리지 않는다")
                .contains("한 결함은 한 번만 감점한다").contains("established_rubric 을 그대로 쓴다").contains("missingInfoQuestions");
    }

    @Test
    @DisplayName("답변 평가 요청에 이 주제의 검증 장부(물은 횟수 포함)와 평가 지도가 들어간다")
    void evaluationMessageCarriesLedgerAndMap() {
        AnswerEvaluationOutput.Issue metric = new AnswerEvaluationOutput.Issue("metric_baseline", "RESULT", "HIGH", "30% 측정 기준 없음");
        AnswerEvaluationInput.TopicContext topic = new AnswerEvaluationInput.TopicContext(2, 2, "metric_baseline",
                List.of(new AnswerEvaluationInput.OpenIssue(metric, 2)),
                List.of(new AnswerEvaluationOutput.ResolvedIssue("own_role", "VERIFIED", "본인이 쿼리 튜닝")),
                List.of(new AnswerEvaluationOutput.TopicCompetency("EVIDENCE", "근거", 2)));
        AnswerEvaluationOutput.InterviewAssessment map = new AnswerEvaluationOutput.InterviewAssessment(
                List.of(new AnswerEvaluationOutput.AreaStatus("CREDIBILITY", "PARTIAL", 2, "Q2 수치 근거 부족")), false, "동기 영역이 비어 있음");
        String message = ExecutivePrompts.evaluationMessage(input(false, topic, map, List.of("Q1 주제에서 확인 안 됨: 역할"), true));
        assertThat(message).contains("<topic_ledger>").contains("metric_baseline").contains("2회 (더 묻지 말 것)")
                .contains("own_role → VERIFIED").contains("EVIDENCE 2점");
        assertThat(message).contains("<evaluation_map>").contains("CREDIBILITY: PARTIAL 2점").contains("동기 영역이 비어 있음");
        assertThat(message).contains("<earlier_topic_findings>").contains("<closing>");

        String fresh = ExecutivePrompts.evaluationMessage(input(false));
        assertThat(fresh).contains("새 주제의 첫 답변").contains("아직 없음").doesNotContain("<closing>");
    }

    private static AnswerEvaluationInput input(boolean spoken) {
        return input(spoken, null, null, List.of(), false);
    }

    private static AnswerEvaluationInput input(boolean spoken, AnswerEvaluationInput.TopicContext topic, AnswerEvaluationOutput.InterviewAssessment map,
                                               List<String> earlier, boolean closing) {
        InterviewContext context = new InterviewContext("케이사인", null, null, null, 2, List.of());
        return new AnswerEvaluationInput(context, List.of(), 1, "MAIN", "간단하게 자기소개 부탁드립니다.", "의도", List.of("LOGIC"),
                "저는 백엔드 개발자입니다", 1, List.of(), topic, map, earlier, closing, 0, List.of(), spoken, null, null, null);
    }
}
