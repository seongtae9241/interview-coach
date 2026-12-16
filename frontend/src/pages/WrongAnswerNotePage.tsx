import { useEffect, useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { InterviewSession, WrongAnswerNote } from '../api/types'
import { EstimatedProgress } from '../components/ProgressBar'

/**
 * 오답 노트: 객관식에서 틀렸거나 주관식 60점 미만이었던 질문을 모아 본다.
 * 다시 풀어서 맞히면 '다시 맞힘'으로 바뀌고 기본 목록에서 빠진다.
 */
export function WrongAnswerNotePage() {
  const navigate = useNavigate()
  const [note, setNote] = useState<WrongAnswerNote | null>(null)
  const [includeResolved, setIncludeResolved] = useState(false)
  const [categoryFilter, setCategoryFilter] = useState('')
  const [retryCount, setRetryCount] = useState(10)
  const [starting, setStarting] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<WrongAnswerNote>(`/api/wrong-answers?includeResolved=${includeResolved}`)
      .then(setNote)
      .catch((error) => setErrorText(errorMessage(error)))
  }, [includeResolved])

  // 분야 필터는 받은 목록 안에서 고른다 (오답이 있는 분야만 보여 주려고)
  const categoryOptions = useMemo(() => {
    const optionsByCode = new Map<string, string>()
    note?.items.forEach((item) => optionsByCode.set(item.category, item.categoryDisplayName))
    return [...optionsByCode.entries()]
  }, [note])

  const shownItems = (note?.items ?? []).filter((item) => !categoryFilter || item.category === categoryFilter)
  const unresolvedInFilter = shownItems.filter((item) => !item.resolved).length

  const startRetry = async () => {
    setStarting(true)
    setErrorText('')
    try {
      const openedSession = await api.post<InterviewSession>('/api/interviews', {
        categories: categoryFilter ? [categoryFilter] : [],
        questionCount: Math.max(3, retryCount),
        wrongOnly: true,
      })
      navigate(`/interview/${openedSession.sessionId}`)
    } catch (error) {
      setErrorText(errorMessage(error))
      setStarting(false)
    }
  }

  return (
    <>
      <h1>오답 노트</h1>
      <p className="muted">객관식에서 틀렸거나 주관식에서 60점 미만이었던 질문이 모입니다. 다시 풀어서 맞히면 목록에서 빠집니다.</p>

      {note && (
        <section className="card">
          <div className="card-title-row">
            <strong>남은 오답 {note.unresolvedCount}개</strong>
            <span className="muted small">지금까지 틀린 질문 {note.totalWrongQuestionCount}개</span>
          </div>
          <div className="chip-row retry-count-row">
            {[5, 10, 20, 50].map((count) => (
              <button key={count} type="button" className={`chip ${retryCount === count ? 'chip-on' : ''}`} onClick={() => setRetryCount(count)}>
                {count}문항
              </button>
            ))}
          </div>
          <button className="primary wide" onClick={startRetry} disabled={starting || unresolvedInFilter === 0}>
            {starting ? '면접관 입장 중…' : `오답 다시 풀기${categoryFilter ? ' (선택한 분야)' : ''}`}
          </button>
          <EstimatedProgress active={starting} expectedSeconds={3} label="틀린 질문을 모아 면접을 준비하는 중" />
          <p className="muted small">틀렸던 방식 그대로 다시 묻습니다. 객관식을 틀렸으면 객관식, 주관식 점수가 낮았으면 주관식으로 나옵니다.</p>
        </section>
      )}

      <div className="filter-row">
        <select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
          <option value="">전체 분야</option>
          {categoryOptions.map(([code, displayName]) => <option key={code} value={code}>{displayName}</option>)}
        </select>
        <label className="inline-check no-wrap">
          <input type="checkbox" checked={includeResolved} onChange={(event) => setIncludeResolved(event.target.checked)} /> 다시 맞힌 것도 보기
        </label>
      </div>

      {errorText && <p className="error-text">{errorText}</p>}
      {note && shownItems.length === 0 && (
        <p className="muted">{note.totalWrongQuestionCount === 0 ? '아직 틀린 문제가 없습니다. 모의 면접을 보면 틀린 문제가 여기에 모입니다.' : '남은 오답이 없습니다. 모두 다시 맞혔어요! 👏'}</p>
      )}

      <ul className="history-list">
        {shownItems.map((item) => (
          <li key={item.questionId} className="card history-item">
            <Link to={`/history/${item.lastWrongAnswerId}`}>
              <div className="card-title-row">
                <strong>{item.topic}</strong>
                {item.resolved
                  ? <span className="badge badge-good">다시 맞힘</span>
                  : <span className="badge badge-weak">틀림 {item.wrongCount}회</span>}
              </div>
              <p className="muted small">
                {item.categoryDisplayName} · {'★'.repeat(item.difficulty)} · {new Date(item.lastWrongAt).toLocaleString('ko-KR')}에 틀림
              </p>
              <p>{item.interviewerQuestion}</p>
              <p className="answer-preview">
                내 답: {item.lastWrongMode === 'MULTIPLE_CHOICE' ? '(객관식) ' : `(주관식 ${item.lastWrongScore ?? '-'}점) `}{item.lastWrongPreview || '(빈 답변)'}
              </p>
              <p className="muted small">눌러서 정답·해설·모범 답안 보기 →</p>
            </Link>
          </li>
        ))}
      </ul>
    </>
  )
}
