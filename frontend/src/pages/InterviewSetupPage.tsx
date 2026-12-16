import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { Category, InterviewSession } from '../api/types'
import { DIFFICULTY_LABELS } from '../components/QuestionMeta'
import { EstimatedProgress } from '../components/ProgressBar'

/** 모의 면접 설정: 분야와 질문 수를 고른다 */
export function InterviewSetupPage() {
  const navigate = useNavigate()
  const [categories, setCategories] = useState<Category[]>([])
  const [selectedCategories, setSelectedCategories] = useState<string[]>([])
  const [questionCount, setQuestionCount] = useState(5)
  // 출제할 난이도 범위 (양 끝 포함). 기본은 전체 1~3
  const [minDifficulty, setMinDifficulty] = useState(1)
  const [maxDifficulty, setMaxDifficulty] = useState(3)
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

  /**
   * 난이도 칩을 누르면 범위를 바꾼다.
   * 범위 밖을 누르면 그쪽으로 넓히고, 범위의 끝을 누르면 그 끝을 한 칸 줄인다 (한 칸만 남으면 그대로).
   * 예) 1~3 에서 '기초'를 누르면 2~3, 2~3 에서 '기초'를 누르면 다시 1~3.
   */
  const toggleDifficulty = (level: number) => {
    if (level < minDifficulty) { setMinDifficulty(level); return }
    if (level > maxDifficulty) { setMaxDifficulty(level); return }
    if (minDifficulty === maxDifficulty) return
    if (level === minDifficulty) { setMinDifficulty(level + 1); return }
    if (level === maxDifficulty) { setMaxDifficulty(level - 1); return }
    // 가운데(중급)를 빼면 범위가 끊기므로, 가운데만 남긴다
    setMinDifficulty(level)
    setMaxDifficulty(level)
  }

  const startInterview = async () => {
    setStarting(true)
    setErrorText('')
    try {
      const openedSession = await api.post<InterviewSession>('/api/interviews', { categories: selectedCategories, questionCount, minDifficulty, maxDifficulty })
      navigate(`/interview/${openedSession.sessionId}`)
    } catch (error) {
      setErrorText(errorMessage(error))
      setStarting(false)
    }
  }

  return (
    <>
      <h1>모의 면접 시작</h1>
      <p className="muted">분야를 고르지 않으면 전체에서 출제합니다. 복습할 때가 된 질문이 먼저 나오고, 나머지는 아직 안 풀어 본 질문 중 면접 단골 질문일수록 자주 뽑힙니다.</p>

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

      <section className="card">
        <h3>난이도 범위</h3>
        <div className="chip-row">
          {[1, 2, 3].map((level) => (
            <button key={level} type="button" aria-pressed={level >= minDifficulty && level <= maxDifficulty}
                    className={`chip ${level >= minDifficulty && level <= maxDifficulty ? 'chip-on' : ''}`}
                    onClick={() => toggleDifficulty(level)}>
              {DIFFICULTY_LABELS[level]} {'★'.repeat(level)}
            </button>
          ))}
        </div>
        <p className="muted small">
          {minDifficulty === maxDifficulty
            ? `${DIFFICULTY_LABELS[minDifficulty]} 질문만 냅니다.`
            : `${DIFFICULTY_LABELS[minDifficulty]}부터 ${DIFFICULTY_LABELS[maxDifficulty]}까지 냅니다.`}
          {' '}범위 밖 난이도는 출제하지 않고, 범위 안에서는 단골 질문이 더 자주 나옵니다.
        </p>
      </section>

      {errorText && <p className="error-text">{errorText}</p>}
      <button className="primary wide" onClick={startInterview} disabled={starting}>
        {starting ? '면접관 입장 중…' : '면접 시작'}
      </button>
      <EstimatedProgress active={starting} expectedSeconds={3} label="질문을 고르고 면접을 준비하는 중" />
    </>
  )
}
