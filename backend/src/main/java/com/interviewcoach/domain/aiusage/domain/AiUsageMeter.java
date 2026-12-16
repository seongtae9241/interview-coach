package com.interviewcoach.domain.aiusage.domain;

/**
 * AI 호출 하나(기능 한 번 사용)에 쓴 토큰을 모으는 계량기.
 *
 * <p>회사 분석처럼 한 기능이 Claude API 를 여러 번 부르는 경우가 있어, 응답이 올 때마다 add 로 더한다.
 * 호출이 실패해도 그때까지 온 응답의 토큰은 이미 과금됐으므로, 서비스는 finally 에서 이 값으로 정산한다.
 *
 * <p>limitMicroUsd 는 이 회원에게 남아 있던 예산이다. 여러 번 호출하는 기능은 중간중간 isOverLimit 을 보고 멈춘다.
 * 회사 분석은 백그라운드 스레드에서 돌기 때문에 메서드를 synchronized 로 둔다.
 */
public class AiUsageMeter {

    private final Long chargeId;
    private final AiPricing pricing;
    private final long limitMicroUsd;

    private long inputTokens;
    private long outputTokens;
    private long cacheCreationTokens;
    private long cacheReadTokens;
    private long webSearchRequests;

    public AiUsageMeter(Long chargeId, AiPricing pricing, long limitMicroUsd) {
        this.chargeId = chargeId;
        this.pricing = pricing;
        this.limitMicroUsd = limitMicroUsd;
    }

    /** 테스트·키 없는 환경용: 장부에 남기지 않고 한도도 없는 계량기 */
    public static AiUsageMeter untracked() {
        return new AiUsageMeter(null, AiPricing.FREE, Long.MAX_VALUE);
    }

    /** API 응답 하나의 usage 를 더한다 */
    public synchronized void add(long inputTokens, long outputTokens, long cacheCreationTokens, long cacheReadTokens, long webSearchRequests) {
        this.inputTokens += inputTokens;
        this.outputTokens += outputTokens;
        this.cacheCreationTokens += cacheCreationTokens;
        this.cacheReadTokens += cacheReadTokens;
        this.webSearchRequests += webSearchRequests;
    }

    public synchronized long costMicroUsd() {
        return pricing.costMicroUsd(inputTokens, outputTokens, cacheCreationTokens, cacheReadTokens, webSearchRequests);
    }

    /** 남은 예산을 다 썼는가 (여러 번 호출하는 기능이 다음 호출 전에 확인) */
    public boolean isOverLimit() {
        return costMicroUsd() >= limitMicroUsd;
    }

    public Long chargeId() {
        return chargeId;
    }

    public synchronized long inputTokens() {
        return inputTokens;
    }

    public synchronized long outputTokens() {
        return outputTokens;
    }

    public synchronized long cacheCreationTokens() {
        return cacheCreationTokens;
    }

    public synchronized long cacheReadTokens() {
        return cacheReadTokens;
    }

    public synchronized long webSearchRequests() {
        return webSearchRequests;
    }
}
