import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { Category, InterviewSession } from '../api/types'

/** 모의 면접 설정: 분야와 질문 수를 고른다 */
export function InterviewSetupPage() {
  const navigate = useNavigate()
  const [categories, setCategories] = useState<Category[]>([])
  const [selectedCategories, setSelectedCategories] = useState<string[]>([])
  const [questionCount, setQuestionCount] = useState(5)
  const [starting, setStarting] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<Category[]>('/api/questions/categories').then(setCategories).catch((error) => setErrorText(errorMessage(error)))
  }, [])

  // "백엔드 / CS / 프론트엔드 / 경험" 처럼 묶어서 보여 준다
  const categoryGroups = useMemo(() => {
    const groupedCategories = new Map<string, Category[]>()
    categories.forEach((category) => {
      groupedCategories.set(category.groupName, [...(groupedCategories.get(category.groupName) ?? []), category])
    })
    return [...groupedCategories.entries()]
  }, [categories])

  const toggleCategory = (categoryCode: string) => {
    setSelectedCategories((previous) =>
      previous.includes(categoryCode) ? previous.filter((code) => code !== categoryCode) : [...previous, categoryCode])
  }

  const startInterview = async () => {
    setStarting(true)
    setErrorText('')
    try {
      const openedSession = await api.post<InterviewSession>('/api/interviews', { categories: selectedCategories, questionCount })
      navigate(`/interview/${openedSession.sessionId}`)
    } catch (error) {
      setErrorText(errorMessage(error))
      setStarting(false)
    }
  }

  return (
    <>
      <h1>모의 면접 시작</h1>
      <p className="muted">분야를 고르지 않으면 전체에서 출제합니다. 복습할 때가 된 질문이 먼저 나오고, 나머지는 아직 안 풀어 본 쉬운 질문부터 채웁니다.</p>

      {categoryGroups.map(([groupName, groupCategories]) => (
        <section key={groupName} className="card">
          <h3>{groupName}</h3>
          <div className="chip-row">
            {groupCategories.map((category) => (
              <button key={category.category} type="button"
                      className={`chip ${selectedCategories.includes(category.category) ? 'chip-on' : ''}`}
                      onClick={() => toggleCategory(category.category)}>
                {category.displayName} <span className="muted small">{category.questionCount}</span>
              </button>
            ))}
          </div>
        </section>
      ))}

      <section className="card">
        <h3>질문 수</h3>
        <div className="chip-row">
          {[5, 10, 20, 30, 50, 100].map((count) => (
            <button key={count} type="button" className={`chip ${questionCount === count ? 'chip-on' : ''}`} onClick={() => setQuestionCount(count)}>
              {count}문항
            </button>
          ))}
        </div>
      </section>

      {errorText && <p className="error-text">{errorText}</p>}
      <button className="primary wide" onClick={startInterview} disabled={starting}>
        {starting ? '면접관 입장 중…' : '면접 시작'}
      </button>
    </>
  )
}
