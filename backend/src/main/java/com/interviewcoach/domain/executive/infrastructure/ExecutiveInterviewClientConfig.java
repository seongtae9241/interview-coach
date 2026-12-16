package com.interviewcoach.domain.executive.infrastructure;

import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;
import com.interviewcoach.domain.feedback.infrastructure.AiClientConfig;
import com.interviewcoach.domain.feedback.infrastructure.AiProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/** AI 키가 있을 때만 임원 면접관 클라이언트를 만든다 (없으면 임원 면접 시작 시 안내 오류) */
@Configuration
public class ExecutiveInterviewClientConfig {

    @Bean
    @Conditional(AiClientConfig.AiApiKeyPresentCondition.class)
    public ExecutiveInterviewClient claudeExecutiveInterviewClient(AiProperties aiProperties, ExecutiveKnowledgeBase knowledgeBase) {
        return new ClaudeExecutiveInterviewClient(aiProperties, knowledgeBase);
    }
}
