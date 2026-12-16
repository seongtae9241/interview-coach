import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { SessionSummary } from '../api/types'
import { CorrectBadge, ScoreBadge } from '../components/ScoreBadge'
import { PageLoading } from '../components/ProgressBar'

/** 면접이 끝난 뒤 한눈에 보는 결과표 */
export function SessionSummaryPage() {
  const { sessionId } = useParams()
  const [summary, setSummary] = useState<SessionSummary | null>(null)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<SessionSummary>(`/api/interviews/${sessionId}/summary`).then(setSummary).catch((error) => setErrorText(errorMessage(error)))
  }, [sessionId])

  if (errorText) return <p className="error-text">{errorText}</p>
  if (!summary) return <PageLoading />

  return (
    <>
      <h1>면접 결과</h1>
      <section className="stat-grid">
        <div className="stat-tile"><div className="stat-value">{summary.answeredCount}/{summary.totalQuestionCount}</div><div className="stat-label">답한 질문</div></div>
        <div className="stat-tile"><div className="stat-value">{summary.multipleChoiceCorrectCount}/{summary.multipleChoiceCount}</div><div className="stat-label">객관식 정답</div></div>
        <div className="stat-tile"><div className="stat-value">{summary.subjectiveAverageScore ?? '-'}</div><div className="stat-label">주관식 평균</div></div>
      </section>
      <section className="card">
        <table className="data-table">
          <thead><tr><th>#</th><th>질문</th><th>방식</th><th>결과</th></tr></thead>
          <tbody>
            {summary.items.map((item) => (
              <tr key={item.sequence}>
                <td>{item.sequence}</td>
                <td>
                  {item.answerRecordId ? <Link to={`/history/${item.answerRecordId}`}>{item.topic}</Link> : item.topic}
                  <div className="muted small">{item.categoryDisplayName}</div>
                </td>
                <td>{item.answerMode === 'MULTIPLE_CHOICE' ? '객관식' : '주관식'}</td>
                <td>
                  {item.skipped ? <span className="badge badge-muted">넘어감</span>
                    : item.answerMode === 'MULTIPLE_CHOICE' ? <CorrectBadge correct={item.correct} /> : <ScoreBadge score={item.score} />}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
      <div className="action-row">
        <Link className="button primary" to="/interview/new">한 번 더</Link>
        <Link className="button" to="/report">약점 분석 보기</Link>
        <Link className="button" to="/wrong-answers">오답 노트</Link>
      </div>
    </>
  )
}
