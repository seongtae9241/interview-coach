package com.interviewcoach.domain.executive.infrastructure;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.CacheControlEphemeral;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlockParam;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import com.interviewcoach.domain.feedback.infrastructure.AiReviewUnavailableException;
import com.interviewcoach.domain.feedback.infrastructure.ClaudeUsageRecorder;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

/**
 * Claude 로 임원 면접관을 구현한다.
 *
 * <p>비용 절감: 시스템 프롬프트를 두 블록으로 나눠 둘 다 캐시한다 (cache_control).
 * 지식 블록(프레임워크·규칙, 수천 토큰)은 모든 면접이 공유하고, 면접 맥락 블록은 한 면접 동안 같다.
 * 같은 면접에서 답할 때마다 이 부분은 정가의 1/20 정도(캐시 읽기)로 처리된다.
 *
 * <p>구조화 출력(outputConfig)으로 응답 모양을 강제하므로 JSON 파싱 실패가 없다.
 */
@Slf4j
public class ClaudeExecutiveInterviewClient implements ExecutiveInterviewClient {

    private static final long EVALUATION_MAX_TOKENS = 16_000L;
    private static final long FINAL_REPORT_MAX_TOKENS = 20_000L;
    private static final long EXAMPLE_CHECK_MAX_TOKENS = 8_000L;

    private final AnthropicClient anthropicClient;
    private final String modelName;
    private final String knowledgePrompt;
    private volatile int schemaIndex; // AnswerEvaluationSchemas.IN_ORDER 중 지금 쓰는 형식

    public ClaudeExecutiveInterviewClient(AiProperties aiProperties, ExecutiveKnowledgeBase knowledgeBase) {
        this.anthropicClient = AnthropicOkHttpClient.builder()
                .apiKey(aiProperties.apiKey())
                .timeout(aiProperties.requestTimeout())
                .maxRetries(2)
                .build();
        this.modelName = aiProperties.model();
        this.knowledgePrompt = ExecutivePrompts.knowledgeBlock(knowledgeBase); // 바뀌지 않으므로 한 번만 만든다 (바이트가 같아야 캐시가 맞는다)
    }

    @Override
    public AnswerEvaluationOutput evaluateAnswer(AnswerEvaluationInput input, AiUsageMeter usageMeter) {
        List<Class<? extends AnswerEvaluationSchemas.EvaluationSchema>> schemas = AnswerEvaluationSchemas.IN_ORDER;
        for (int index = schemaIndex; ; index++) {
            Class<? extends AnswerEvaluationSchemas.EvaluationSchema> schema = schemas.get(index);
            try {
                return evaluate(input, schema, usageMeter).toOutput();
            } catch (AiReviewUnavailableException failure) {
                if (!isGrammarTooLarge(failure) || index + 1 >= schemas.size()) {
                    throw failure;
                }
                // 스키마가 커서 거절됐다: 다음부터는 바로 더 작은 형식으로 보낸다 (매번 15초씩 버리지 않게)
                schemaIndex = Math.max(schemaIndex, index + 1);
                log.warn("답변 평가 스키마 {} 가 거절되어 {} 로 평가합니다", schema.getSimpleName(), schemas.get(index + 1).getSimpleName());
            }
        }
    }

    private <T> T evaluate(AnswerEvaluationInput input, Class<T> schema, AiUsageMeter usageMeter) {
        StructuredMessageCreateParams<T> request = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(EVALUATION_MAX_TOKENS)
                .systemOfTextBlockParams(systemBlocks(input.context()))
                .outputConfig(schema)
                .addUserMessage(ExecutivePrompts.evaluationMessage(input))
                .build();
        return callStructured(request, "임원 면접 답변 평가", usageMeter);
    }

    /** API 가 "The compiled grammar is too large" 로 거절했는가 */
    static boolean isGrammarTooLarge(AiReviewUnavailableException failure) {
        return failure.getCause() instanceof AnthropicServiceException serviceError
                && serviceError.statusCode() == 400
                && String.valueOf(serviceError.body()).toLowerCase().contains("grammar");
    }

    @Override
    public ExampleCheckOutput checkExample(AnswerEvaluationInput input, AnswerEvaluationOutput evaluation, AiUsageMeter usageMeter) {
        // 실제 답변 평가와 같은 시스템 블록(같은 지침·같은 캐시)을 쓴다: 채점 기준이 달라지지 않게
        StructuredMessageCreateParams<ExampleCheckOutput> request = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(EXAMPLE_CHECK_MAX_TOKENS)
                .systemOfTextBlockParams(systemBlocks(input.context()))
                .outputConfig(ExampleCheckOutput.class)
                .addUserMessage(ExecutivePrompts.exampleCheckMessage(input, evaluation))
                .build();
        return callStructured(request, "임원 면접 추천 답변 검증", usageMeter);
    }

    @Override
    public FinalReportOutput writeFinalReport(FinalReportInput input, AiUsageMeter usageMeter) {
        StructuredMessageCreateParams<FinalReportOutput> request = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(FINAL_REPORT_MAX_TOKENS)
                .systemOfTextBlockParams(systemBlocks(input.context()))
                .outputConfig(FinalReportOutput.class)
                .addUserMessage(ExecutivePrompts.finalReportMessage(input))
                .build();
        return callStructured(request, "임원 면접 종합 평가", usageMeter);
    }

    @Override
    public String modelName() {
        return modelName;
    }

    private List<TextBlockParam> systemBlocks(InterviewContext context) {
        CacheControlEphemeral cache = CacheControlEphemeral.builder().build();
        return List.of(
                TextBlockParam.builder().text(knowledgePrompt).cacheControl(cache).build(),
                TextBlockParam.builder().text(ExecutivePrompts.contextBlock(context)).cacheControl(cache).build());
    }

    private <T> T callStructured(StructuredMessageCreateParams<T> request, String purpose, AiUsageMeter usageMeter) {
        try {
            StructuredMessage<T> response = anthropicClient.messages().create(request);
            ClaudeUsageRecorder.record(usageMeter, response.usage());
            Optional<StopReason> stopReason = response.stopReason();
            if (stopReason.isPresent() && StopReason.REFUSAL.equals(stopReason.get())) {
                log.warn("[{}] 모델이 요청을 거절함 details={}", purpose, response.stopDetails().map(String::valueOf).orElse("-"));
                throw new AiReviewUnavailableException(purpose + ": 모델이 요청을 거절했습니다");
            }
            if (stopReason.isPresent() && StopReason.MAX_TOKENS.equals(stopReason.get())) {
                throw new AiReviewUnavailableException(purpose + ": 응답이 최대 길이에서 잘렸습니다");
            }
            return response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(textBlock -> textBlock.text())
                    .findFirst()
                    .orElseThrow(() -> new AiReviewUnavailableException(purpose + ": 응답에 결과가 없습니다"));
        } catch (UnauthorizedException invalidKey) {
            log.error("[{}] Claude API 키가 거부되었습니다.", purpose);
            throw new AiReviewUnavailableException(purpose + ": 인증 실패", invalidKey);
        } catch (RateLimitException rateLimited) {
            log.warn("[{}] Claude API 요청 한도 초과", purpose);
            throw new AiReviewUnavailableException(purpose + ": 요청 한도 초과", rateLimited);
        } catch (AnthropicServiceException serviceError) {
            // 오류 본문(type·message)은 원인 파악에 필요하다. API 키는 응답 본문에 들어 있지 않다
            log.warn("[{}] Claude API 오류 status={} body={}", purpose, serviceError.statusCode(), abbreviate(String.valueOf(serviceError.body())));
            throw new AiReviewUnavailableException(purpose + ": API 오류", serviceError);
        } catch (AnthropicIoException networkError) {
            log.warn("[{}] Claude API 네트워크 오류: {}", purpose, networkError.getMessage());
            throw new AiReviewUnavailableException(purpose + ": 네트워크 오류", networkError);
        }
    }

    private static String abbreviate(String text) {
        return text.length() <= 600 ? text : text.substring(0, 600) + "…";
    }
}
