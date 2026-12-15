import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { AnswerHistoryItem, Category, PageResponse } from '../api/types'
import { CorrectBadge, ScoreBadge } from '../components/ScoreBadge'

/** 지금까지 한 모든 답변을 한곳에 모아 본다 (분야·방식 필터, 페이지) */
export function HistoryPage() {
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryFilter, setCategoryFilter] = useState('')
  const [modeFilter, setModeFilter] = useState('')
  const [pageNumber, setPageNumber] = useState(0)
  const [historyPage, setHistoryPage] = useState<PageResponse<AnswerHistoryItem> | null>(null)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<Category[]>('/api/questions/categories').then(setCategories).catch(() => undefined)
  }, [])

  useEffect(() => {
    const searchParams = new URLSearchParams({ page: String(pageNumber) })
    if (categoryFilter) searchParams.set('category', categoryFilter)
    if (modeFilter) searchParams.set('mode', modeFilter)
    api.get<PageResponse<AnswerHistoryItem>>(`/api/answers?${searchParams}`).then(setHistoryPage).catch((error) => setErrorText(errorMessage(error)))
  }, [categoryFilter, modeFilter, pageNumber])

  const totalPages = historyPage?.page?.totalPages ?? historyPage?.totalPages ?? 1

  return (
    <>
      <h1>답변 기록</h1>
      <div className="filter-row">
        <select value={categoryFilter} onChange={(event) => { setCategoryFilter(event.target.value); setPageNumber(0) }}>
          <option value="">전체 분야</option>
          {categories.map((category) => <option key={category.category} value={category.category}>{category.displayName}</option>)}
        </select>
        <select value={modeFilter} onChange={(event) => { setModeFilter(event.target.value); setPageNumber(0) }}>
          <option value="">객관식 + 주관식</option>
          <option value="MULTIPLE_CHOICE">객관식만</option>
          <option value="SUBJECTIVE">주관식만</option>
        </select>
      </div>

      {errorText && <p className="error-text">{errorText}</p>}
      {historyPage && historyPage.content.length === 0 && <p className="muted">아직 기록이 없습니다. 모의 면접을 시작해 보세요.</p>}

      <ul className="history-list">
        {historyPage?.content.map((historyItem) => (
          <li key={historyItem.answerRecordId} className="card history-item">
            <Link to={`/history/${historyItem.answerRecordId}`}>
              <div className="card-title-row">
                <strong>{historyItem.topic}</strong>
                {historyItem.answerMode === 'MULTIPLE_CHOICE'
                  ? <CorrectBadge correct={historyItem.correct} />
                  : <ScoreBadge score={historyItem.aiScore ?? historyItem.keywordScore} label={historyItem.aiScore !== null ? 'AI' : undefined} />}
              </div>
              <p className="muted small">{historyItem.categoryDisplayName} · {historyItem.answerMode === 'MULTIPLE_CHOICE' ? '객관식' : '주관식'} · {new Date(historyItem.answeredAt).toLocaleString('ko-KR')}</p>
              <p className="answer-preview">{historyItem.answerPreview}</p>
            </Link>
          </li>
        ))}
      </ul>

      {totalPages > 1 && (
        <div className="pager">
          <button disabled={pageNumber === 0} onClick={() => setPageNumber(pageNumber - 1)}>이전</button>
          <span>{pageNumber + 1} / {totalPages}</span>
          <button disabled={pageNumber + 1 >= totalPages} onClick={() => setPageNumber(pageNumber + 1)}>다음</button>
        </div>
      )}
    </>
  )
}
