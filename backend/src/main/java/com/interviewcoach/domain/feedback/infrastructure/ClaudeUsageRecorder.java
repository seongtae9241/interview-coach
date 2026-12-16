package com.interviewcoach.domain.feedback.infrastructure;

import com.anthropic.models.messages.ServerToolUsage;
import com.anthropic.models.messages.Usage;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;

/**
 * Claude 응답의 usage(토큰 수, 웹 검색 횟수)를 계량기에 옮긴다.
 * SDK 타입을 다루는 일은 infrastructure 에만 두고, 계량기(도메인)는 숫자만 받는다.
 */
public final class ClaudeUsageRecorder {

    private ClaudeUsageRecorder() {
    }

    public static void record(AiUsageMeter usageMeter, Usage usage) {
        if (usageMeter == null || usage == null) {
            return;
        }
        usageMeter.add(usage.inputTokens(), usage.outputTokens(),
                usage.cacheCreationInputTokens().orElse(0L),
                usage.cacheReadInputTokens().orElse(0L),
                usage.serverToolUse().map(ServerToolUsage::webSearchRequests).orElse(0L));
    }
}
