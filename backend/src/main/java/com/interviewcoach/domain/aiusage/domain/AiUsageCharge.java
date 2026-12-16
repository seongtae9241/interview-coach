package com.interviewcoach.domain.aiusage.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * AI 사용 장부의 한 줄 (기능 한 번 사용).
 *
 * <p>상태 흐름: RESERVED(호출 전에 예상 비용을 잡아 둠) → SETTLED(실제 토큰으로 비용 확정).
 * 예산을 계산할 때 RESERVED 는 잡아 둔 금액, SETTLED 는 실제 비용으로 센다.
 * 이렇게 해야 같은 회원이 동시에 여러 요청을 보내도 아직 끝나지 않은 호출까지 예산에 들어간다.
 */
@Getter
@Entity
@Table(name = "ai_usage_charge")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiUsageCharge extends BaseTimeEntity {

    public enum Status { RESERVED, SETTLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 탈퇴하면 null 로 지운다 (익명 기록으로 서비스 전체 사용량에만 남음) */
    @Column(name = "member_id")
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AiFeature feature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(name = "reserved_micro_usd", nullable = false)
    private long reservedMicroUsd;

    @Column(name = "cost_micro_usd")
    private Long costMicroUsd;

    @Column(name = "input_tokens", nullable = false)
    private long inputTokens;

    @Column(name = "output_tokens", nullable = false)
    private long outputTokens;

    @Column(name = "cache_creation_tokens", nullable = false)
    private long cacheCreationTokens;

    @Column(name = "cache_read_tokens", nullable = false)
    private long cacheReadTokens;

    @Column(name = "web_search_requests", nullable = false)
    private long webSearchRequests;

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    public static AiUsageCharge reserve(Long memberId, AiFeature feature) {
        AiUsageCharge charge = new AiUsageCharge();
        charge.memberId = memberId;
        charge.feature = feature;
        charge.status = Status.RESERVED;
        charge.reservedMicroUsd = feature.getReservationMicroUsd();
        return charge;
    }

    /** 실제 사용량으로 확정한다. 이미 확정된 줄은 다시 바꾸지 않는다 */
    public void settle(AiUsageMeter meter, LocalDateTime now) {
        if (status == Status.SETTLED) {
            return;
        }
        this.inputTokens = meter.inputTokens();
        this.outputTokens = meter.outputTokens();
        this.cacheCreationTokens = meter.cacheCreationTokens();
        this.cacheReadTokens = meter.cacheReadTokens();
        this.webSearchRequests = meter.webSearchRequests();
        this.costMicroUsd = meter.costMicroUsd();
        this.status = Status.SETTLED;
        this.settledAt = now;
    }
}
