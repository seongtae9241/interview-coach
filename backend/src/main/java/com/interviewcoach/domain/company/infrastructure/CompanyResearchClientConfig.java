package com.interviewcoach.domain.company.infrastructure;

import com.interviewcoach.domain.feedback.infrastructure.AiClientConfig;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/** AI 키가 있을 때만 회사 분석 클라이언트를 만든다 (AI 첨삭과 같은 키·모델 설정을 쓴다) */
@Configuration
public class CompanyResearchClientConfig {

    @Bean
    @Conditional(AiClientConfig.AiApiKeyPresentCondition.class)
    public CompanyResearchClient claudeCompanyResearchClient(AiProperties aiProperties) {
        return new ClaudeCompanyResearchClient(aiProperties);
    }
}
