package com.interviewcoach.domain.feedback.infrastructure;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

/**
 * Claude API(공식 Java SDK)로 답변을 첨삭한다.
 *
 * <p>구조화 출력: outputConfig(AnswerReviewOutput.class) 로 응답 JSON 스키마를 강제하고, SDK 가 바로 자바 객체로 바꿔 준다.
 * <p>실패 처리: 키 오류·요청 과다·네트워크 오류·모델 거절(refusal)을 모두 AiReviewUnavailableException 으로 바꿔
 * 서비스 계층이 "키워드 분석만 보여 주기"로 우아하게 물러설 수 있게 한다.
 * <p>이 클래스는 키가 설정됐을 때만 빈으로 등록된다 (AiClientConfig).
 */
@Slf4j
public class ClaudeAiReviewClient implements AiReviewClient {

    private static final long ANSWER_REVIEW_MAX_TOKENS = 16_000L;
    private static final long STUDY_PLAN_MAX_TOKENS = 16_000L;

    private final AnthropicClient anthropicClient;
    private final String modelName;

    public ClaudeAiReviewClient(AiProperties aiProperties) {
        this.anthropicClient = AnthropicOkHttpClient.builder()
                .apiKey(aiProperties.apiKey())          // 환경변수에서 읽은 키를 그대로 넘긴다 (로그에 남기지 않음)
                .timeout(aiProperties.requestTimeout())
                .maxRetries(2)                          // 429·5xx 는 SDK 가 알아서 두 번까지 재시도
                .build();
        this.modelName = aiProperties.model();
    }

    @Override
    public AnswerReviewOutput reviewAnswer(AnswerReviewInput reviewInput, AiUsageMeter usageMeter) {
        StructuredMessageCreateParams<AnswerReviewOutput> reviewRequest = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(ANSWER_REVIEW_MAX_TOKENS)
                .system(ReviewPromptTemplates.ANSWER_REVIEW_SYSTEM_PROMPT)
                .outputConfig(AnswerReviewOutput.class)
                .addUserMessage(ReviewPromptTemplates.buildAnswerReviewMessage(reviewInput))
                .build();
        return callStructured(reviewRequest, "답변 첨삭", usageMeter);
    }

    @Override
    public StudyPlanOutput createStudyPlan(StudyPlanInput studyPlanInput, AiUsageMeter usageMeter) {
        StructuredMessageCreateParams<StudyPlanOutput> studyPlanRequest = MessageCreateParams.builder()
                .model(modelName)
                .maxTokens(STUDY_PLAN_MAX_TOKENS)
                .system(ReviewPromptTemplates.STUDY_PLAN_SYSTEM_PROMPT)
                .outputConfig(StudyPlanOutput.class)
                .addUserMessage(ReviewPromptTemplates.buildStudyPlanMessage(studyPlanInput))
                .build();
        return callStructured(studyPlanRequest, "학습 계획", usageMeter);
    }

    @Override
    public String modelName() {
        return modelName;
    }

    /** 요청을 보내고, 거절·잘림을 확인한 뒤 첫 번째 구조화 텍스트 블록을 꺼낸다 */
    private <T> T callStructured(StructuredMessageCreateParams<T> structuredRequest, String purpose, AiUsageMeter usageMeter) {
        try {
            StructuredMessage<T> structuredResponse = anthropicClient.messages().create(structuredRequest);
            ClaudeUsageRecorder.record(usageMeter, structuredResponse.usage()); // 거절·잘림이어도 토큰은 과금되므로 먼저 기록
            Optional<StopReason> stopReason = structuredResponse.stopReason();
            if (stopReason.isPresent() && StopReason.REFUSAL.equals(stopReason.get())) {
                throw new AiReviewUnavailableException(purpose + ": 모델이 요청을 거절했습니다");
            }
            if (stopReason.isPresent() && StopReason.MAX_TOKENS.equals(stopReason.get())) {
                throw new AiReviewUnavailableException(purpose + ": 응답이 최대 길이에서 잘렸습니다");
            }
            return structuredResponse.content().stream()
                    .flatMap(contentBlock -> contentBlock.text().stream())
                    .map(typedTextBlock -> typedTextBlock.text())
                    .findFirst()
                    .orElseThrow(() -> new AiReviewUnavailableException(purpose + ": 응답에 결과가 없습니다"));
        } catch (UnauthorizedException invalidKey) {
            log.error("[{}] Claude API 키가 거부되었습니다. ANTHROPIC_API_KEY 환경변수를 확인하세요.", purpose);
            throw new AiReviewUnavailableException(purpose + ": 인증 실패", invalidKey);
        } catch (RateLimitException rateLimited) {
            log.warn("[{}] Claude API 요청 한도 초과", purpose);
            throw new AiReviewUnavailableException(purpose + ": 요청 한도 초과", rateLimited);
        } catch (AnthropicServiceException serviceError) {
            log.warn("[{}] Claude API 오류 status={}", purpose, serviceError.statusCode());
            throw new AiReviewUnavailableException(purpose + ": API 오류", serviceError);
        } catch (AnthropicIoException networkError) {
            log.warn("[{}] Claude API 네트워크 오류: {}", purpose, networkError.getMessage());
            throw new AiReviewUnavailableException(purpose + ": 네트워크 오류", networkError);
        }
    }
}
