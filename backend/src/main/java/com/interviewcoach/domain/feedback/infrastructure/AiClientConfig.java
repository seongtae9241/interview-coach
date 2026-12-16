package com.interviewcoach.domain.feedback.infrastructure;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * 키가 있을 때만 Claude 클라이언트 빈을 만든다.
 * 키가 없으면 빈이 아예 없고, 서비스는 Optional&lt;AiReviewClient&gt; 가 비어 있음을 보고
 * AI 첨삭 대신 키워드 기반 분석만 제공한다 (데모·로컬 개발에서도 앱이 온전히 돈다).
 */
@Slf4j
@Configuration
public class AiClientConfig {

    @Bean
    @Conditional(AiApiKeyPresentCondition.class)
    public AiReviewClient claudeAiReviewClient(AiProperties aiProperties) {
        log.info("AI 첨삭 사용: {}", aiProperties); // toString 이 키를 가린다
        return new ClaudeAiReviewClient(aiProperties);
    }

    /** app.ai.api-key 가 비어 있지 않을 때만 참 (빈 문자열도 "없음"으로 본다) */
    public static class AiApiKeyPresentCondition implements Condition {
        @Override
        public boolean matches(ConditionContext conditionContext, AnnotatedTypeMetadata annotatedTypeMetadata) {
            String configuredApiKey = conditionContext.getEnvironment().getProperty("app.ai.api-key", "");
            return !configuredApiKey.isBlank();
        }
    }
}
