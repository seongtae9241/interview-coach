import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { Dashboard, SessionListItem } from '../api/types'
import { PageLoading } from '../components/ProgressBar'

/** 첫 화면: 오늘 복습할 것, 진행 상황, 이어하기 */
export function DashboardPage() {
  const [dashboard, setDashboard] = useState<Dashboard | null>(null)
  const [recentSessions, setRecentSessions] = useState<SessionListItem[]>([])
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<Dashboard>('/api/dashboard').then(setDashboard).catch((error) => setErrorText(errorMessage(error)))
    api.get<SessionListItem[]>('/api/interviews').then(setRecentSessions).catch(() => undefined)
  }, [])

  if (errorText) return <p className="error-text">{errorText}</p>
  if (!dashboard) return <PageLoading />

  const progressPercent = Math.round((dashboard.seenQuestionCount / Math.max(dashboard.totalQuestionCount, 1)) * 100)
  const inProgressSession = recentSessions.find((session) => session.status === 'IN_PROGRESS')

  return (
    <>
      <h1>{dashboard.nickname}님, 오늘도 한 문제씩.</h1>

      <section className="stat-grid">
        <StatTile label="오늘 복습할 질문" value={dashboard.dueReviewCount} highlight={dashboard.dueReviewCount > 0} />
        <StatTile label="풀어 본 질문" value={`${dashboard.seenQuestionCount} / ${dashboard.totalQuestionCount}`} />
        <StatTile label="주관식으로 올라간 질문" value={dashboard.subjectiveUnlockedCount} />
        <StatTile label="지금까지 한 답변" value={dashboard.totalAnswerCount} />
      </section>

      <div className="progress-bar" aria-label={`전체 진도 ${progressPercent}%`}>
        <div className="progress-fill" style={{ width: `${progressPercent}%` }} />
      </div>
      <p className="muted small">전체 질문 중 {progressPercent}%를 한 번 이상 풀었습니다.</p>

      <section className="action-row">
        {inProgressSession && (
          <Link className="button primary" to={`/interview/${inProgressSession.sessionId}`}>진행 중인 면접 이어하기</Link>
        )}
        <Link className={`button ${inProgressSession ? '' : 'primary'}`} to="/interview/new">새 모의 면접 시작</Link>
        <Link className="button" to="/report">내 약점 보기</Link>
        <Link className="button" to="/company">지원 회사 분석</Link>
        <Link className="button" to="/wrong-answers">오답 노트</Link>
      </section>

      <section className="card">
        <h2>이렇게 훈련해요</h2>
        <ol className="how-list">
          <li><strong>객관식</strong>으로 처음 만난 개념을 떠올립니다.</li>
          <li>맞히면 다음부터는 같은 질문을 <strong>말로 설명하는 주관식</strong>으로 받습니다.</li>
          <li>잘 답할수록 복습 간격이 1일 → 3일 → 7일 → 14일 → 30일로 늘어나고, 못 답하면 금방 다시 나옵니다.</li>
          <li>답변마다 면접관의 <strong>꼬리질문</strong>까지 확인하고, AI 첨삭으로 더 나은 답변을 익힙니다.</li>
          <li>지원할 회사 이름을 넣으면 <strong>회사 분석</strong>이 회사·공고를 조사해 준비할 분야와 예상 질문을 뽑아 줍니다.</li>
        </ol>
        {!dashboard.aiAvailable && <p className="muted small">현재 서버에 AI 키가 없어 AI 첨삭은 꺼져 있고, 키워드 채점만 동작합니다.</p>}
      </section>

      {recentSessions.length > 0 && (
        <section className="card">
          <h2>최근 면접</h2>
          <ul className="plain-list">
            {recentSessions.slice(0, 5).map((session) => (
              <li key={session.sessionId}>
                <Link to={session.status === 'IN_PROGRESS' ? `/interview/${session.sessionId}` : `/interview/${session.sessionId}/summary`}>
                  {new Date(session.startedAt).toLocaleString('ko-KR')} · {session.categoriesDisplay} · {session.totalQuestionCount}문항
                </Link>
                <span className="muted small"> {session.status === 'IN_PROGRESS' ? `진행 중 (${session.currentSequence}번째)` : '완료'}</span>
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  )
}

function StatTile({ label, value, highlight }: { label: string; value: number | string; highlight?: boolean }) {
  return (
    <div className={`stat-tile ${highlight ? 'stat-highlight' : ''}`}>
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  )
}
