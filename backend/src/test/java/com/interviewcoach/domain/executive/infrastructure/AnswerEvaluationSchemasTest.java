package com.interviewcoach.domain.executive.infrastructure;

import com.anthropic.core.JsonValue;
import com.anthropic.core.http.Headers;
import com.anthropic.errors.BadRequestException;
import com.anthropic.models.messages.MessageCreateParams;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewUnavailableException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerEvaluationSchemasTest {

    @Test
    void rubricLinesBecomeCoreAndSupportingWithStableIds() {
        AnswerEvaluationSchemas.Flat flat = new AnswerEvaluationSchemas.Flat("지원 동기", List.of(
                "CORE | MET | 회사를 고른 이유 | 인증 제품 언급",
                "SUPPORTING | MISSING | 장기 계획 |",
                " core |partial| 입사 후 역할 | 기여 | 근거에 | 들어간 막대",
                "   "),
                84, "총평", List.of(), List.of(), List.of(), List.of("장기 계획"), List.of(), "방향", "추천", 90, List.of("담당 고객 수는?"),
                List.of("근속 이유"), "", "의도", null, null, null);

        AnswerEvaluationOutput output = flat.toOutput();

        assertThat(output.rubric().questionFocus()).isEqualTo("지원 동기");
        assertThat(output.rubric().core()).extracting(AnswerEvaluationOutput.Criterion::id).containsExactly("core_1", "core_2");
        assertThat(output.rubric().core().get(1).status()).isEqualTo("PARTIAL");
        assertThat(output.rubric().core().get(1).evidence()).isEqualTo("기여 | 근거에 | 들어간 막대");
        assertThat(output.rubric().supporting()).extracting(AnswerEvaluationOutput.Criterion::description).containsExactly("장기 계획");
        assertThat(output.rubric().verifyLater()).containsExactly("근속 이유");
        assertThat(output.exampleCheck().expectedScore()).isEqualTo(90);
        assertThat(output.exampleCheck().missingInfoQuestions()).containsExactly("담당 고객 수는?");
        assertThat(output.optionalImprovements()).containsExactly("장기 계획");
    }

    @Test
    void minimalKeepsRubricAndExpectedScore() {
        AnswerEvaluationOutput output = new AnswerEvaluationSchemas.Minimal(List.of("CORE | MET | 경력 요약 | 두 회사"), 88, "총평", List.of(), List.of(),
                List.of(), List.of(), "방향", "추천", 91, "", "의도", null, null, null).toOutput();
        assertThat(output.rubric().core()).hasSize(1);
        assertThat(output.exampleCheck().expectedScore()).isEqualTo(91);
        assertThat(AnswerEvaluationSchemas.rubric("", List.of(" ", "CORE | MET |  | "), List.of())).isNull();
    }

    @Test
    void legacyOutputHasNoRubric() {
        AnswerEvaluationOutput output = new AnswerEvaluationSchemas.Legacy(70, "총평", List.of(), List.of(), List.of(), List.of(), "방향", "", "", "의도",
                null, null, null).toOutput();
        assertThat(output.rubric()).isNull();
        assertThat(output.exampleCheck()).isNull();
    }

    @Test
    void onlyGrammarTooLargeTriggersFallback() {
        BadRequestException grammar = BadRequestException.builder().headers(Headers.builder().build())
                .body(JsonValue.from(Map.of("type", "error", "error", Map.of("type", "invalid_request_error",
                        "message", "The compiled grammar is too large, which would cause performance issues.")))).build();
        BadRequestException other = BadRequestException.builder().headers(Headers.builder().build())
                .body(JsonValue.from(Map.of("type", "error", "error", Map.of("message", "prompt is too long")))).build();

        assertThat(ClaudeExecutiveInterviewClient.isGrammarTooLarge(new AiReviewUnavailableException("x", grammar))).isTrue();
        assertThat(ClaudeExecutiveInterviewClient.isGrammarTooLarge(new AiReviewUnavailableException("x", other))).isFalse();
        assertThat(ClaudeExecutiveInterviewClient.isGrammarTooLarge(new AiReviewUnavailableException("x"))).isFalse();
    }

    @Test
    void schemasShrinkInTheOrderTheyAreTried() {
        assertThat(schemaSize(AnswerEvaluationSchemas.Flat.class)).isLessThan(schemaSize(AnswerEvaluationOutput.class));
        assertThat(schemaSize(AnswerEvaluationSchemas.Minimal.class)).isLessThan(schemaSize(AnswerEvaluationSchemas.Flat.class));
        assertThat(schemaSize(AnswerEvaluationSchemas.Legacy.class)).isLessThan(schemaSize(AnswerEvaluationSchemas.Minimal.class));
    }

    /** 설명 문구를 뺀 스키마 구조 크기 (속성 수) */
    private static int schemaSize(Class<?> schema) {
        String json = MessageCreateParams.builder().model("m").maxTokens(1).addUserMessage("x").outputConfig(schema).build()
                .rawParams()._body().toString();
        return json.split("\"type\"|type=", -1).length;
    }
}
