package com.interviewcoach.domain.aiusage;

import com.interviewcoach.domain.aiusage.application.AiBudgetService;
import com.interviewcoach.domain.aiusage.domain.AiFeature;
import com.interviewcoach.domain.aiusage.domain.AiPricing;
import com.interviewcoach.domain.aiusage.domain.AiUsageMeter;
import com.interviewcoach.domain.member.domain.Member;
import com.interviewcoach.domain.member.domain.MemberRepository;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 회원별 AI 예산(이 테스트는 1달러로 고정)이 실제 토큰 비용으로 계산되고, 넘으면 Claude 를 부르기 전에 막히는지 확인 */
@SpringBootTest(properties = "app.ai.budget.per-member-usd=1.00") // 경계 계산을 1달러 기준으로 검증
@ActiveProfiles("local")
class AiBudgetServiceTest {

    @Autowired
    private AiBudgetService aiBudgetService;

    @Autowired
    private MemberRepository memberRepository;

    private Long newMember(String loginId) {
        return memberRepository.save(Member.register(loginId, "hash", "예산", LocalDateTime.now())).getId();
    }

    @Test
    @DisplayName("Opus 5.5 단가: 입력 100만 토큰 4달러, 출력 100만 토큰 20달러, 웹 검색 1회 0.01달러")
    void pricingIsComputedInMicroUsd() {
        AiPricing opusPricing = new AiPricing(new BigDecimal("4"), new BigDecimal("20"), new BigDecimal("5"),
                new BigDecimal("0.2"), new BigDecimal("10"));
        // 입력 3,000 = 0.012달러, 출력 2,000 = 0.04달러, 검색 3회 = 0.03달러
        assertThat(opusPricing.costMicroUsd(3_000, 2_000, 0, 0, 3)).isEqualTo(82_000L);
    }

    @Test
    @DisplayName("실제 비용으로 정산하고, 1달러를 다 쓰면 다음 호출은 시작 전에 거절된다")
    void budgetIsEnforcedWithActualCost() {
        Long memberId = newMember("budget_user");

        // 출력 4만 토큰 = 0.8달러를 쓴 첨삭 한 번
        AiUsageMeter expensiveCall = aiBudgetService.reserve(memberId, AiFeature.ANSWER_REVIEW);
        expensiveCall.add(0, 40_000, 0, 0, 0);
        aiBudgetService.settle(expensiveCall);
        assertThat(aiBudgetService.status(memberId).usedUsd()).isEqualByComparingTo("0.80");
        assertThat(aiBudgetService.status(memberId).remainingUsd()).isEqualByComparingTo("0.20");

        // 남은 0.2달러로 첨삭(예약 0.1달러)은 되지만, 회사 분석(예약 0.5달러)은 안 된다
        assertThatThrownBy(() -> aiBudgetService.reserve(memberId, AiFeature.COMPANY_RESEARCH))
                .isInstanceOf(BusinessException.class)
                .extracting(error -> ((BusinessException) error).getErrorCode())
                .isEqualTo(ErrorCode.AI_BUDGET_EXCEEDED);
        AiUsageMeter cheapCall = aiBudgetService.reserve(memberId, AiFeature.ANSWER_REVIEW);
        cheapCall.add(0, 10_000, 0, 0, 0); // 0.2달러
        aiBudgetService.settle(cheapCall);

        assertThat(aiBudgetService.status(memberId).remainingUsd()).isEqualByComparingTo("0.00");
        assertThatThrownBy(() -> aiBudgetService.reserve(memberId, AiFeature.ANSWER_REVIEW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("진행 중인 호출도 예약 금액만큼 예산에 들어가, 동시에 여러 번 눌러도 예산을 넘지 못한다")
    void inFlightReservationsCount() {
        Long memberId = newMember("budget_burst");
        aiBudgetService.reserve(memberId, AiFeature.COMPANY_RESEARCH); // 0.5달러 예약 (아직 진행 중)
        aiBudgetService.reserve(memberId, AiFeature.COMPANY_RESEARCH); // 1.0달러까지 예약

        assertThatThrownBy(() -> aiBudgetService.reserve(memberId, AiFeature.ANSWER_REVIEW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("실패해서 토큰을 쓰지 않은 호출은 0달러로 정산되어 예산이 돌아온다")
    void failedCallReturnsBudget() {
        Long memberId = newMember("budget_refund");
        AiUsageMeter failedCall = aiBudgetService.reserve(memberId, AiFeature.STUDY_PLAN);
        aiBudgetService.settle(failedCall);

        assertThat(aiBudgetService.status(memberId).usedUsd()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("여러 번 호출하는 기능은 계량기로 남은 예산을 넘었는지 알 수 있다")
    void meterKnowsWhenOverLimit() {
        Long memberId = newMember("budget_meter");
        AiUsageMeter meter = aiBudgetService.reserve(memberId, AiFeature.COMPANY_RESEARCH);
        meter.add(100_000, 20_000, 0, 0, 10); // 0.4 + 0.4 + 0.1 = 0.9달러
        assertThat(meter.isOverLimit()).isFalse();
        meter.add(0, 5_000, 0, 0, 0); // +0.1달러 → 1.0달러
        assertThat(meter.isOverLimit()).isTrue();
    }
}
