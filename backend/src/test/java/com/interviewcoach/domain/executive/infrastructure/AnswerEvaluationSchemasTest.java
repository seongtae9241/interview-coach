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
    void compactRubricIsSplitIntoCoreAndSupportingWithStableIds() {
        AnswerEvaluationSchemas.Rubric rubric = new AnswerEvaluationSchemas.Rubric("지원 동기", List.of(
                new AnswerEvaluationSchemas.Criterion("CORE", "회사를 고른 이유", "MET", "인증 제품"),
                new AnswerEvaluationSchemas.Criterion("SUPPORTING", "장기 계획", "MISSING", ""),
                new AnswerEvaluationSchemas.Criterion(" core ", "입사 후 역할", "PARTIAL", "기여")), List.of("근속 이유"));
        AnswerEvaluationSchemas.Compact compact = new AnswerEvaluationSchemas.Compact(rubric, 84, "총평", List.of(), List.of(), List.of(), List.of("장기 계획"),
                List.of(), "방향", "추천", 90, List.of("담당 고객 수는?"), "", "의도", null, null, null);

        AnswerEvaluationOutput output = compact.toOutput();

        assertThat(output.rubric().core()).extracting(AnswerEvaluationOutput.Criterion::id).containsExactly("core_1", "core_2");
        assertThat(output.rubric().supporting()).extracting(AnswerEvaluationOutput.Criterion::id).containsExactly("supporting_1");
        assertThat(output.rubric().verifyLater()).containsExactly("근속 이유");
        assertThat(output.exampleCheck().expectedScore()).isEqualTo(90);
        assertThat(output.exampleCheck().missingInfoQuestions()).containsExactly("담당 고객 수는?");
        assertThat(output.optionalImprovements()).containsExactly("장기 계획");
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
    void compactSchemaIsSmallerThanTheRejectedOne() {
        assertThat(schemaSize(AnswerEvaluationSchemas.Compact.class)).isLessThan(schemaSize(AnswerEvaluationOutput.class));
        assertThat(schemaSize(AnswerEvaluationSchemas.Legacy.class)).isLessThan(schemaSize(AnswerEvaluationSchemas.Compact.class));
    }

    /** 설명 문구를 뺀 스키마 구조 크기 (속성 수) */
    private static int schemaSize(Class<?> schema) {
        String json = MessageCreateParams.builder().model("m").maxTokens(1).addUserMessage("x").outputConfig(schema).build()
                .rawParams()._body().toString();
        return json.split("\"type\"|type=", -1).length;
    }
}
