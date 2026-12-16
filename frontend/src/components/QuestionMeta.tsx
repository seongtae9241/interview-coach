/** 난이도·중요도를 사람이 읽는 말로 바꿔 주는 작은 배지들 */

export const DIFFICULTY_LABELS: Record<number, string> = { 1: '기초', 2: '중급', 3: '심화' }
export const IMPORTANCE_LABELS: Record<number, string> = { 3: '단골', 2: '자주', 1: '가끔' }

/** 난이도 배지: 기초 ★ / 중급 ★★ / 심화 ★★★ */
export function DifficultyBadge({ difficulty }: { difficulty: number }) {
  return <span className={`badge level-badge level-${difficulty}`} title="난이도">{DIFFICULTY_LABELS[difficulty] ?? difficulty} {'★'.repeat(difficulty)}</span>
}

/**
 * 중요도 배지: 면접에 얼마나 자주 나오는 질문인지 (단골일수록 모의 면접에 자주 출제).
 * 근거도 함께 보여 준다 — 공개 기술면접 질문 모음 몇 곳에 실렸는지, 자료가 없으면 "AI 추정".
 */
export function ImportanceBadge({ importance, sourceCount, estimated }: { importance: number; sourceCount: number; estimated: boolean }) {
  const basisText = estimated ? 'AI 추정' : `${sourceCount}곳`
  const titleText = estimated
    ? '공개 면접 질문 모음에 자료가 부족해 AI 가 추정한 중요도입니다'
    : `공개 기술면접 질문 모음 ${TOTAL_FREQUENCY_SOURCES}곳 중 ${sourceCount}곳에 실린 질문입니다`
  return (
    <span className={`badge importance-badge importance-${importance}`} title={titleText}>
      {IMPORTANCE_LABELS[importance] ?? importance} <span className="importance-basis">{basisText}</span>
    </span>
  )
}

/** 중요도를 셀 때 살펴본 공개 기술면접 질문 모음 수 (seed 의 importanceBasis 와 같은 기준) */
export const TOTAL_FREQUENCY_SOURCES = 27
