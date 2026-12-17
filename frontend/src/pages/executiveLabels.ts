/** 임원 면접 화면에서 같이 쓰는 이름표 */

export const PRESSURE_LABELS: Record<number, { name: string; description: string }> = {
  1: { name: '부드럽게', description: '편한 분위기, 꼬리 질문 1개까지' },
  2: { name: '보통', description: '일반적인 임원 면접, 꼬리 질문 2개까지' },
  3: { name: '압박', description: '반론·압박 질문 포함, 꼬리 질문 3개까지' },
}

export const QUESTION_TYPE_LABELS: Record<string, string> = {
  SELF_INTRO: '자기소개', MOTIVATION: '지원 동기', COMPANY_INDUSTRY: '회사·산업', JOB_EXPERTISE: '직무', ACHIEVEMENT: '성과',
  TEAMWORK: '협업', CONFLICT: '갈등', RESPONSIBILITY_INITIATIVE: '책임·주도', FAILURE_CRISIS: '실패·위기', VALUES_ETHICS: '가치관',
  SELF_AWARENESS: '자기 인식', TURNOVER: '이직', LONG_TERM_GOAL: '장기 목표', PRESSURE: '압박', UNEXPECTED: '돌발', CLOSING: '마무리',
  FOLLOW_UP: '꼬리 질문',
}

export const COMPETENCY_LABELS: Record<string, string> = {
  LOGIC: '논리·전달', EVIDENCE: '구체성·검증 가능성', JOB_FIT: '직무 이해', ORG_FIT: '조직 적합성·협업', COMMITMENT: '입사 의지·장기 근속',
  OWNERSHIP: '책임감·주도성', RESILIENCE: '회복탄력성·압박 대응', INTEGRITY: '가치관·정직', GROWTH: '자기 인식·성장',
}

/** 점수(0~100) → 배지 색 */
export function scoreBadgeClass(score: number): string {
  if (score >= 75) return 'badge-good'
  if (score >= 55) return 'badge-normal'
  return 'badge-weak'
}

/** 실전 점수 → 판정 배지 색 (서버 판정 기준 80 / 68 / 55 와 맞춤) */
export function verdictBadgeClass(score: number, verdict?: string | null): string {
  if (verdict?.startsWith('판정 보류')) return 'badge-muted' // 답이 적어 판정하지 않음: 점수가 높아도 초록색으로 보이지 않게
  if (score >= 80) return 'badge-good'
  if (score >= 55) return 'badge-normal'
  return 'badge-weak'
}
