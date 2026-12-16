/** 난이도·중요도를 사람이 읽는 말로 바꿔 주는 작은 배지들 */

export const DIFFICULTY_LABELS: Record<number, string> = { 1: '기초', 2: '중급', 3: '심화' }
export const IMPORTANCE_LABELS: Record<number, string> = { 3: '단골', 2: '자주', 1: '가끔' }

/** 난이도 배지: 기초 ★ / 중급 ★★ / 심화 ★★★ */
export function DifficultyBadge({ difficulty }: { difficulty: number }) {
  return <span className={`badge level-badge level-${difficulty}`} title="난이도">{DIFFICULTY_LABELS[difficulty] ?? difficulty} {'★'.repeat(difficulty)}</span>
}

/** 중요도 배지: 면접에 얼마나 자주 나오는 질문인지 (단골일수록 모의 면접에 자주 출제) */
export function ImportanceBadge({ importance }: { importance: number }) {
  return <span className={`badge importance-badge importance-${importance}`} title="면접 출제 빈도">{IMPORTANCE_LABELS[importance] ?? importance}</span>
}
