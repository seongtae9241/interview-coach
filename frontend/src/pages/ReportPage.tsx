import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { StudyPlan, WeaknessReport } from '../api/types'
import { ScoreBadge } from '../components/ScoreBadge'
import { EstimatedProgress, PageLoading } from '../components/ProgressBar'

/** 약점 분석: 분야별 실력, 자주 빠뜨린 개념, 아쉬웠던 답변, 그리고 학습 계획 */
export function ReportPage() {
  const [report, setReport] = useState<WeaknessReport | null>(null)
  const [studyPlan, setStudyPlan] = useState<StudyPlan | null>(null)
  const [planLoading, setPlanLoading] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<WeaknessReport>('/api/reports/weakness').then(setReport).catch((error) => setErrorText(errorMessage(error)))
    api.get<StudyPlan | undefined>('/api/reports/study-plan').then((latestPlan) => setStudyPlan(latestPlan ?? null)).catch(() => undefined)
  }, [])

  const createPlan = async () => {
    setPlanLoading(true)
    setErrorText('')
    try {
      setStudyPlan(await api.post<StudyPlan>('/api/reports/study-plan'))
    } catch (error) {
      setErrorText(errorMessage(error))
    } finally {
      setPlanLoading(false)
    }
  }

  if (!report) return errorText ? <p className="error-text">{errorText}</p> : <PageLoading text="약점 분석 중…" />

  const practicedCategories = report.categoryStats.filter((stat) => stat.multipleChoiceAttempts + stat.subjectiveAttempts > 0)

  return (
    <>
      <h1>약점 분석</h1>
      <section className="stat-grid">
        <div className="stat-tile"><div className="stat-value">{report.multipleChoiceAccuracy ?? '-'}{report.multipleChoiceAccuracy !== null && '%'}</div><div className="stat-label">객관식 정답률</div></div>
        <div className="stat-tile"><div className="stat-value">{report.subjectiveAverageScore ?? '-'}</div><div className="stat-label">주관식 평균 점수</div></div>
        <div className="stat-tile"><div className="stat-value">{report.dueReviewCount}</div><div className="stat-label">복습 대기</div></div>
        <div className="stat-tile"><div className="stat-value">{report.totalAnswerCount}</div><div className="stat-label">총 답변</div></div>
      </section>

      <section className="card">
        <h2>분야별 실력</h2>
        {practicedCategories.length === 0 ? <p className="muted">아직 기록이 없습니다.</p> : (
          <table className="data-table">
            <thead><tr><th>분야</th><th>객관식</th><th>주관식</th><th>판정</th></tr></thead>
            <tbody>
              {practicedCategories.map((stat) => (
                <tr key={stat.category}>
                  <td>{stat.displayName}<div className="muted small">{stat.seenQuestions}/{stat.totalQuestions}문항 풀이</div></td>
                  <td>{stat.multipleChoiceAccuracy === null ? '-' : `${stat.multipleChoiceAccuracy}%`}<div className="muted small">{stat.multipleChoiceAttempts}회</div></td>
                  <td><ScoreBadge score={stat.subjectiveAverageScore} /><div className="muted small">{stat.subjectiveAttempts}회</div></td>
                  <td><span className={`badge ${stat.level === '보강 필요' ? 'badge-weak' : stat.level === '양호' ? 'badge-good' : 'badge-muted'}`}>{stat.level}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      {report.frequentlyMissedConcepts.length > 0 && (
        <section className="card">
          <h2>자주 빠뜨리는 개념</h2>
          <p className="muted small">주관식 답변에서 언급하지 못한 핵심 키워드와 AI 가 지적한 개념을 합친 순위입니다.</p>
          <div className="keyword-row">
            {report.frequentlyMissedConcepts.map((missed) => <span key={missed.concept} className="badge badge-weak">{missed.concept} ×{missed.missedCount}</span>)}
          </div>
        </section>
      )}

      {report.regretfulAnswers.length > 0 && (
        <section className="card">
          <h2>아쉬웠던 답변</h2>
          <ul className="plain-list">
            {report.regretfulAnswers.map((regretful) => (
              <li key={regretful.answerRecordId}>
                <Link to={`/history/${regretful.answerRecordId}`}>{regretful.topic}</Link> <ScoreBadge score={regretful.score} />
                <div className="muted small">{regretful.aiSummary ?? regretful.answerPreview}</div>
              </li>
            ))}
          </ul>
        </section>
      )}

      {report.weakQuestions.length > 0 && (
        <section className="card">
          <h2>다시 볼 질문</h2>
          <ul className="plain-list">
            {report.weakQuestions.map((weak) => (
              <li key={weak.questionId}>
                {weak.topic} <span className="muted small">({weak.categoryDisplayName}, {weak.attemptCount}회 시도, {weak.currentMode === 'SUBJECTIVE' ? '주관식' : '객관식'} 단계)</span>
              </li>
            ))}
          </ul>
        </section>
      )}

      <section className="card">
        <div className="card-title-row">
          <h2>학습 계획</h2>
          <button className="primary" onClick={createPlan} disabled={planLoading}>{planLoading ? '계획 세우는 중…' : studyPlan ? '새로 만들기' : '학습 계획 만들기'}</button>
        </div>
        <EstimatedProgress active={planLoading} expectedSeconds={40} label="약점 기록을 분석해 학습 계획을 세우는 중" />
        {errorText && <p className="error-text">{errorText}</p>}
        {studyPlan && (
          <>
            <p className="lead">{studyPlan.plan.diagnosis}</p>
            {studyPlan.plan.focusTopics.length > 0 && <h4>먼저 보강할 주제</h4>}
            <ol>
              {studyPlan.plan.focusTopics.map((focusTopic) => (
                <li key={focusTopic.topic}><strong>{focusTopic.topic}</strong> — {focusTopic.reason}<div className="muted small">{focusTopic.howToStudy}</div></li>
              ))}
            </ol>
            <h4>답변 습관</h4>
            <ul>{studyPlan.plan.answerHabitTips.map((tip) => <li key={tip}>{tip}</li>)}</ul>
            <h4>7일 계획</h4>
            <ul className="plain-list">{studyPlan.plan.sevenDayPlan.map((dayPlan) => <li key={dayPlan}>{dayPlan}</li>)}</ul>
            <p className="muted small">{studyPlan.source === 'AI' ? `AI(${studyPlan.modelName})가 실제 답변을 읽고 작성` : '통계 기반 기본 계획 (AI 키가 설정되면 AI 가 작성합니다)'}</p>
          </>
        )}
      </section>
    </>
  )
}
