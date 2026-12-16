import { useEffect, useState } from 'react'
import { api, errorMessage } from '../api/client'
import type { Category, QuestionStudy } from '../api/types'

/** 질문 은행: 면접 전에 모범답안·핵심 개념·꼬리질문을 훑어보는 공부용 화면 */
export function QuestionBankPage() {
  const [categories, setCategories] = useState<Category[]>([])
  const [selectedCategory, setSelectedCategory] = useState('JAVA')
  const [questions, setQuestions] = useState<QuestionStudy[]>([])
  const [openQuestionId, setOpenQuestionId] = useState<number | null>(null)
  const [basicOnly, setBasicOnly] = useState(false)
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
      <label className="inline-check">
        <input type="checkbox" checked={basicOnly} onChange={(event) => setBasicOnly(event.target.checked)} /> 기초(★)만 보기
      </label>
      {errorText && <p className="error-text">{errorText}</p>}
      <ul className="question-list">
        {questions.filter((question) => !basicOnly || question.difficulty === 1).map((question) => (
          <li key={question.questionId} className="card">
            <button className="question-toggle" onClick={() => setOpenQuestionId(openQuestionId === question.questionId ? null : question.questionId)}>
              <span className="muted small">{question.code} · {'★'.repeat(question.difficulty)}</span>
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
