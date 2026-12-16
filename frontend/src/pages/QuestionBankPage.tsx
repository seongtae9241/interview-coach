import { useEffect, useState } from 'react'
import { api, errorMessage } from '../api/client'
import type { Category, QuestionStudy } from '../api/types'
import { DifficultyBadge, ImportanceBadge } from '../components/QuestionMeta'

/** 질문 은행: 면접 전에 모범답안·핵심 개념·꼬리질문을 훑어보는 공부용 화면 */
export function QuestionBankPage() {
  const [categories, setCategories] = useState<Category[]>([])
  const [selectedCategory, setSelectedCategory] = useState('JAVA')
  const [questions, setQuestions] = useState<QuestionStudy[]>([])
  const [openQuestionId, setOpenQuestionId] = useState<number | null>(null)
  const [difficultyFilter, setDifficultyFilter] = useState(0) // 0 이면 전체
  const [mustAskOnly, setMustAskOnly] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<Category[]>('/api/questions/categories').then(setCategories).catch((error) => setErrorText(errorMessage(error)))
  }, [])

  useEffect(() => {
    api.get<QuestionStudy[]>(`/api/questions?category=${selectedCategory}`).then(setQuestions).catch((error) => setErrorText(errorMessage(error)))
  }, [selectedCategory])

  return (
    <>
      <h1>질문 은행</h1>
      <div className="chip-row">
        {categories.map((category) => (
          <button key={category.category} className={`chip ${selectedCategory === category.category ? 'chip-on' : ''}`}
                  onClick={() => { setSelectedCategory(category.category); setOpenQuestionId(null) }}>
            {category.displayName}
          </button>
        ))}
      </div>
      <div className="chip-row filter-row">
        {[[0, '전체'], [1, '기초'], [2, '중급'], [3, '심화']].map(([level, label]) => (
          <button key={level} type="button" className={`chip ${difficultyFilter === level ? 'chip-on' : ''}`}
                  onClick={() => setDifficultyFilter(level as number)}>{label}</button>
        ))}
        <label className="inline-check">
          <input type="checkbox" checked={mustAskOnly} onChange={(event) => setMustAskOnly(event.target.checked)} /> 단골만
        </label>
      </div>
      {errorText && <p className="error-text">{errorText}</p>}
      <ul className="question-list">
        {questions
          .filter((question) => difficultyFilter === 0 || question.difficulty === difficultyFilter)
          .filter((question) => !mustAskOnly || question.importance === 3)
          .map((question) => (
          <li key={question.questionId} className="card">
            <button className="question-toggle" onClick={() => setOpenQuestionId(openQuestionId === question.questionId ? null : question.questionId)}>
              <span className="question-meta">
                <span className="muted small">{question.code}</span>
                <DifficultyBadge difficulty={question.difficulty} />
                <ImportanceBadge importance={question.importance} />
              </span>
              <strong>{question.topic}</strong>
              <span>{question.interviewerQuestion}</span>
            </button>
            {openQuestionId === question.questionId && (
              <div className="question-body">
                <h4>모범 답안</h4>
                <p className="pre-wrap">{question.modelAnswer}</p>
                <div className="keyword-row">{question.keyConcepts.map((concept) => <span key={concept} className="badge badge-muted">{concept}</span>)}</div>
                <h4>꼬리질문</h4>
                <ul className="follow-up-list">{question.followUpQuestions.map((followUp) => <li key={followUp}>{followUp}</li>)}</ul>
                {question.source && <p className="muted small">출처·참고: {question.source}</p>}
              </div>
            )}
          </li>
        ))}
      </ul>
    </>
  )
}
