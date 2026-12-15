/** 점수 숫자를 색으로 구분해 보여 준다 (80↑ 좋음 / 50↑ 보통 / 그 아래 보강 필요) */
export function ScoreBadge({ score, label }: { score: number | null | undefined; label?: string }) {
  if (score === null || score === undefined) {
    return <span className="badge badge-muted">{label ? `${label} -` : '-'}</span>
  }
  const tone = score >= 80 ? 'good' : score >= 50 ? 'normal' : 'weak'
  return <span className={`badge badge-${tone}`}>{label ? `${label} ${score}` : score}점</span>
}

/** 객관식 정답/오답 표시 */
export function CorrectBadge({ correct }: { correct: boolean | null }) {
  if (correct === null) return null
  return <span className={`badge ${correct ? 'badge-good' : 'badge-weak'}`}>{correct ? '정답' : '오답'}</span>
}
