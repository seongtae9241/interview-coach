package com.interviewcoach.domain.aiusage.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 토큰 단가 (달러). 모델을 바꾸면 환경변수로 단가도 함께 바꿔야 예산 계산이 맞는다.
 *
 * <p>계산 요령: "100만 토큰당 X달러"이므로 토큰 수 × X 가 곧 micro USD(백만분의 1달러)다.
 *
 * @param inputPerMillionTokens         일반 입력
 * @param outputPerMillionTokens        출력 (생각 토큰 포함)
 * @param cacheWritePerMillionTokens    프롬프트 캐시 저장
 * @param cacheReadPerMillionTokens     프롬프트 캐시 읽기
 * @param webSearchPerThousandRequests  서버 쪽 웹 검색 1000회당
 */
public record AiPricing(BigDecimal inputPerMillionTokens, BigDecimal outputPerMillionTokens, BigDecimal cacheWritePerMillionTokens,
                        BigDecimal cacheReadPerMillionTokens, BigDecimal webSearchPerThousandRequests) {

    static final AiPricing FREE = new AiPricing(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    public long costMicroUsd(long inputTokens, long outputTokens, long cacheCreationTokens, long cacheReadTokens, long webSearchRequests) {
        BigDecimal micro = inputPerMillionTokens.multiply(BigDecimal.valueOf(inputTokens))
                .add(outputPerMillionTokens.multiply(BigDecimal.valueOf(outputTokens)))
                .add(cacheWritePerMillionTokens.multiply(BigDecimal.valueOf(cacheCreationTokens)))
                .add(cacheReadPerMillionTokens.multiply(BigDecimal.valueOf(cacheReadTokens)))
                // 1000회당 X달러 → 1회당 X/1000 달러 → X×1000 micro USD
                .add(webSearchPerThousandRequests.multiply(BigDecimal.valueOf(webSearchRequests * 1000L)));
        return micro.setScale(0, RoundingMode.CEILING).longValueExact(); // 모자라게 세지 않도록 올림
    }
}
