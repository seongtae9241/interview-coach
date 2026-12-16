import { useEffect, useState } from 'react'
import { api, errorMessage } from '../api/client'
import type { Category, QuestionStudy } from '../api/types'
import { DifficultyBadge, ImportanceBadge, TOTAL_FREQUENCY_SOURCES } from '../components/QuestionMeta'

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
                <ImportanceBadge importance={question.importance} sourceCount={question.frequencySources.length}
                                 estimated={question.importanceBasis === 'AI_ESTIMATE'} />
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
                <p className="muted small">
                  {question.importanceBasis === 'AI_ESTIMATE'
                    ? '중요도: 공개 면접 질문 모음에 자료가 부족해 AI 가 추정했습니다.'
                    : question.frequencySources.length === 0
                      ? `중요도: 살펴본 공개 기술면접 질문 모음 ${TOTAL_FREQUENCY_SOURCES}곳 중 실린 곳이 없습니다.`
                      : `중요도: 공개 기술면접 질문 모음 ${TOTAL_FREQUENCY_SOURCES}곳 중 ${question.frequencySources.length}곳에 실렸습니다 — `}
                  {question.importanceBasis === 'PUBLIC_SOURCES' && question.frequencySources.map((repository, index) => (
                    <span key={repository}>{index > 0 && ', '}<a href={`https://github.com/${repository}`} target="_blank" rel="noopener noreferrer">{repository}</a></span>
                  ))}
                </p>
              </div>
            )}
          </li>
        ))}
      </ul>
    </>
  )
}
