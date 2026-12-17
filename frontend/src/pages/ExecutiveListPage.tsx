import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import { formatShortDateTime } from '../api/format'
import type { ExecutiveInterviewListItem } from '../api/types'
import { PageLoading } from '../components/ProgressBar'
import { verdictBadgeClass } from './executiveLabels'

/**
 * 임원 면접 첫 화면: 무엇을 하는 기능인지 설명 + 지난 임원 면접 기록과 점수 추이.
 */
export function ExecutiveListPage() {
  const [interviews, setInterviews] = useState<ExecutiveInterviewListItem[] | null>(null)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<ExecutiveInterviewListItem[]>('/api/executive-interviews')
      .then(setInterviews)
      .catch((error) => { setErrorText(errorMessage(error)); setInterviews([]) })
  }, [])

  const finished = (interviews ?? []).filter((interview) => interview.status === 'FINISHED' && interview.firstAttemptScore !== null)

  return (
    <>
      <h1>임원 면접</h1>
      <section className="card">
        <p className="lead">임원이 묻는 질문에 답하면, 답할 때마다 바로 평가와 좋았던 점·고칠 점을 보여 드립니다.</p>
        <ul className="how-list small">
          <li>임원 면접관이 지원 동기·성과·갈등·실패·가치관을 묻고, 답변에 따라 <strong>꼬리 질문</strong>으로 수치 근거와 본인 역할을 확인합니다.</li>
          <li>평가를 보고 <strong>같은 질문에 다시 답해</strong> 점수가 얼마나 오르는지 확인할 수 있습니다 (질문당 3번까지).</li>
          <li>끝나면 역량별 점수와 12개 항목 <strong>종합 평가</strong>를 받습니다. 실전 점수는 첫 답변 기준입니다.</li>
        </ul>
        <Link to="/executive/new" className="button primary">임원 면접 시작하기</Link>
      </section>

      {interviews === null && <PageLoading />}
      {errorText && <p className="error-text">{errorText}</p>}

      {finished.length >= 2 && (
        <section className="card">
          <h2>실전 점수 추이</h2>
          <ScoreTrend items={[...finished].reverse()} />
        </section>
      )}

      {interviews && interviews.length > 0 && (
        <section className="card">
          <h2>지난 임원 면접</h2>
          <ul className="plain-list">
            {interviews.map((interview) => (
              <li key={interview.interviewId} className="exec-list-item">
                <Link to={`/executive/${interview.interviewId}`}>
                  <strong>{interview.companyName}</strong>
                  {interview.positionName && <span className="muted small"> · {interview.positionName}</span>}
                </Link>
                <div className="muted small">
                  {formatShortDateTime(interview.createdAt)} · {interview.feedbackMode === 'IMMEDIATE' ? '즉시 피드백' : '실전 모드'} · 압박 {interview.pressureLevel}단계
                </div>
                {interview.status === 'FINISHED' && interview.firstAttemptScore !== null ? (
                  <div className="exec-list-score">
                    <span className={`badge ${verdictBadgeClass(interview.firstAttemptScore, interview.verdict)}`}>{interview.verdict}</span>
                    <span className="small">실전 <strong>{interview.firstAttemptScore}</strong>점 · 연습 후 {interview.bestAttemptScore}점</span>
                  </div>
                ) : (
                  <span className="badge badge-muted">진행 중</span>
                )}
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  )
}

/** 실전 점수 막대 (오래된 것 → 최근, 최근 8회) */
function ScoreTrend({ items }: { items: ExecutiveInterviewListItem[] }) {
  const recent = items.slice(-8)
  return (
    <div className="exec-trend" role="img" aria-label={`최근 실전 점수: ${recent.map((item) => item.firstAttemptScore).join(', ')}점`}>
      {recent.map((item) => (
        <div key={item.interviewId} className="exec-trend-col">
          <span className="small">{item.firstAttemptScore}</span>
          <div className="exec-trend-bar" style={{ height: `${Math.max(4, item.firstAttemptScore ?? 0)}%` }} />
          <span className="muted exec-trend-label">{item.companyName.slice(0, 4)}</span>
        </div>
      ))}
    </div>
  )
}
