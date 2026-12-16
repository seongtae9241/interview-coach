package com.interviewcoach.domain.aiusage.application;

import com.interviewcoach.domain.aiusage.domain.AiPricing;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * AI 예산 설정 (application.yml 의 app.ai.budget.*).
 *
 * @param perMemberUsd   회원 한 명이 쓸 수 있는 AI 비용 (기본 3달러)
 * @param period         예산을 다시 채우는 주기. TOTAL 이면 계정당 평생 한 번, MONTHLY 면 매달 1일에 다시 채운다
 * @param serviceDailyUsd 서비스 전체가 하루에 쓸 수 있는 AI 비용. 계정을 여러 개 만들어 예산을 늘리는 경우까지 막는 마지막 안전장치
 * @param pricing        모델 단가 (모델을 바꾸면 같이 바꿔야 한다)
 */
@ConfigurationProperties(prefix = "app.ai.budget")
public record AiBudgetProperties(BigDecimal perMemberUsd, Period period, BigDecimal serviceDailyUsd, AiPricing pricing) {

    public enum Period { TOTAL, MONTHLY }

    public long perMemberMicroUsd() {
        return toMicroUsd(perMemberUsd);
    }

    public long serviceDailyMicroUsd() {
        return toMicroUsd(serviceDailyUsd);
    }

    private static long toMicroUsd(BigDecimal usd) {
        return usd.movePointRight(6).longValue();
    }
}
