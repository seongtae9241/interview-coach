/** 달러 금액 표시: 0.5 → "$0.50" */
export function formatUsd(amount: number): string {
  return `$${amount.toFixed(2)}`
}

/** 날짜·시각 짧게: "12. 16. 오후 03:20" */
export function formatShortDateTime(isoDateTime: string): string {
  return new Date(isoDateTime).toLocaleString('ko-KR', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}
