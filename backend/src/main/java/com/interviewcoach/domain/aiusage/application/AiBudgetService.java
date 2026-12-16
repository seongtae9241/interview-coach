package com.interviewcoach.domain.aiusage.application;

import com.interviewcoach.domain.aiusage.domain.AiFeature;
import com.interviewcoach.domain.aiusage.domain.AiUsageCharge;
import com.interviewcoach.domain.aiusage.domain.AiUsageChargeRepository;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.aiusage.dto.AiBudgetStatus;
import com.interviewcoach.domain.member.domain.MemberRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 회원별 AI 예산(기본 월 3달러)을 지킨다.
 *
 * <p>사용 순서
 * <ol>
 *   <li>reserve: 호출 전에 예상 비용을 잡아 둔다. 남은 예산이 모자라면 여기서 거절 → Claude API 를 아예 부르지 않는다.</li>
 *   <li>(서비스가 Claude 호출, 응답마다 meter 에 토큰을 더함)</li>
 *   <li>settle: 성공이든 실패든 finally 에서 실제 비용으로 확정한다.</li>
 * </ol>
 * 같은 회원의 요청이 동시에 들어와도 예산을 함께 넘지 못하도록, reserve 는 회원 행을 잠그고(SELECT ... FOR UPDATE) 계산한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiBudgetService {

    /** TOTAL 기간의 시작점 (서비스 시작 전 아무 날짜) */
    private static final LocalDateTime BEGINNING = LocalDateTime.of(2000, 1, 1, 0, 0);

    private final AiUsageChargeRepository aiUsageChargeRepository;
    private final MemberRepository memberRepository;
    private final AiBudgetProperties budgetProperties;
    private final Clock applicationClock;

    @Transactional
    public AiUsageMeter reserve(Long memberId, AiFeature feature) {
        memberRepository.findByIdForUpdate(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTHENTICATION_REQUIRED));

        long memberBudget = budgetProperties.perMemberMicroUsd();
        long memberSpent = aiUsageChargeRepository.sumChargedMicroUsd(memberId, periodStart());
        if (memberSpent + feature.getReservationMicroUsd() > memberBudget) {
            throw new BusinessException(ErrorCode.AI_BUDGET_EXCEEDED);
        }
        long serviceSpentToday = aiUsageChargeRepository.sumAllChargedMicroUsd(LocalDate.now(applicationClock).atStartOfDay());
        if (serviceSpentToday + feature.getReservationMicroUsd() > budgetProperties.serviceDailyMicroUsd()) {
            log.warn("서비스 전체 AI 하루 예산 도달: 오늘 {} micro USD 사용", serviceSpentToday);
            throw new BusinessException(ErrorCode.AI_SERVICE_BUDGET_EXCEEDED);
        }

        AiUsageCharge reservedCharge = aiUsageChargeRepository.save(AiUsageCharge.reserve(memberId, feature));
        // 계량기 한도 = 이 회원에게 남아 있던 예산. 여러 번 호출하는 기능은 이 값을 넘기 전에 멈춘다
        return new AiUsageMeter(reservedCharge.getId(), budgetProperties.pricing(), memberBudget - memberSpent);
    }

    /** 실제로 쓴 토큰으로 비용을 확정한다. 호출이 실패해 토큰을 안 썼으면 0달러로 확정되어 예산이 돌아온다 */
    @Transactional
    public void settle(AiUsageMeter meter) {
        if (meter == null || meter.chargeId() == null) {
            return;
        }
        aiUsageChargeRepository.findById(meter.chargeId()).ifPresent(charge -> {
            charge.settle(meter, LocalDateTime.now(applicationClock));
            log.info("AI 사용 정산 chargeId={} feature={} 입력 {} / 출력 {} 토큰, 검색 {}회, {} micro USD", charge.getId(), charge.getFeature(),
                    meter.inputTokens(), meter.outputTokens(), meter.webSearchRequests(), meter.costMicroUsd());
        });
    }

    @Transactional(readOnly = true)
    public AiBudgetStatus status(Long memberId) {
        long budget = budgetProperties.perMemberMicroUsd();
        long spent = aiUsageChargeRepository.sumChargedMicroUsd(memberId, periodStart());
        return new AiBudgetStatus(toUsd(budget), toUsd(spent), toUsd(Math.max(0, budget - spent)), budgetProperties.period().name());
    }

    private LocalDateTime periodStart() {
        if (budgetProperties.period() == AiBudgetProperties.Period.MONTHLY) {
            return LocalDate.now(applicationClock).withDayOfMonth(1).atStartOfDay();
        }
        return BEGINNING;
    }

    private static BigDecimal toUsd(long microUsd) {
        return BigDecimal.valueOf(microUsd).movePointLeft(6).setScale(2, RoundingMode.HALF_UP);
    }
}
