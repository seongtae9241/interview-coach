/** 달러 금액 표시: 0.5 → "$0.50" */
export function formatUsd(amount: number): string {
  return `$${amount.toFixed(2)}`
}
