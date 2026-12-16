package com.interviewcoach.domain.aiusage.dto;

import java.math.BigDecimal;

/**
 * 화면에 보여 줄 AI 예산 현황 (달러, 소수 둘째 자리까지).
 *
 * @param period TOTAL(계정당 한 번) 또는 MONTHLY(매달 다시 채움)
 */
public record AiBudgetStatus(BigDecimal budgetUsd, BigDecimal usedUsd, BigDecimal remainingUsd, String period) {
}
