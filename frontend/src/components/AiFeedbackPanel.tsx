import { useEffect, useState } from 'react'
import { api, errorMessage } from '../api/client'
import type { AiFeedback, AiStatus } from '../api/types'
import { formatUsd } from '../api/format'
import { ScoreBadge } from './ScoreBadge'
import { EstimatedProgress } from './ProgressBar'

/**
 * 주관식 답변 하나에 대한 AI 첨삭.
 * - 이미 받은 첨삭이 있으면 바로 보여 주고, 없으면 "AI 첨삭 받기" 버튼을 보여 준다.
 * - AI 호출은 서버가 하며, 하루 사용량 한도가 있다(남은 횟수 표시).
 */
export function AiFeedbackPanel({ answerRecordId }: { answerRecordId: number }) {
  const [aiFeedback, setAiFeedback] = useState<AiFeedback | null>(null)
  const [aiStatus, setAiStatus] = useState<AiStatus | null>(null)
  const [requesting, setRequesting] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    setAiFeedback(null)
    setErrorText('')
    api.get<AiFeedback | undefined>(`/api/answers/${answerRecordId}/ai-feedback`).then((found) => setAiFeedback(found ?? null)).catch(() => undefined)
    api.get<AiStatus>('/api/ai/status').then(setAiStatus).catch(() => undefined)
  }, [answerRecordId])

  const requestFeedback = async () => {
    setRequesting(true)
    setErrorText('')
    try {
      setAiFeedback(await api.post<AiFeedback>(`/api/answers/${answerRecordId}/ai-feedback`))
      api.get<AiStatus>('/api/ai/status').then(setAiStatus).catch(() => undefined)
    } catch (error) {
      setErrorText(errorMessage(error))
    } finally {
      setRequesting(false)
    }
  }

  if (aiFeedback) {
    return (
      <section className="card ai-card">
        <div className="card-title-row">
          <h3>AI 면접관 첨삭</h3>
          <ScoreBadge score={aiFeedback.score} />
        </div>
        <p className="lead">{aiFeedback.summary}</p>
        <FeedbackList title="잘한 점" items={aiFeedback.strengths} tone="good" />
        <FeedbackList title="고칠 점" items={aiFeedback.improvements} tone="weak" />
        <FeedbackList title="빠진 개념" items={aiFeedback.missingConcepts} tone="weak" />
        <h4>이렇게 답하면 더 좋아요</h4>
        <p className="improved-answer">{aiFeedback.improvedAnswer}</p>
        {aiFeedback.followUpQuestion && (
          <p className="follow-up">💬 면접관의 다음 질문: <strong>{aiFeedback.followUpQuestion}</strong></p>
        )}
        <p className="muted small">모델 {aiFeedback.modelName}</p>
      </section>
    )
  }

  if (aiStatus && !aiStatus.available) {
    return <p className="muted small">AI 첨삭은 서버에 API 키가 설정된 경우에만 사용할 수 있습니다. 지금은 키워드 채점 결과만 제공됩니다.</p>
  }

  return (
    <section className="card ai-card">
      <h3>AI 면접관 첨삭</h3>
      <p className="muted">면접관 입장에서 답변을 평가하고 더 나은 답변을 제안합니다. 30초 정도 걸릴 수 있어요.</p>
      <button className="primary" onClick={requestFeedback} disabled={requesting}>
        {requesting ? '분석 중…' : 'AI 첨삭 받기'}
      </button>
      <EstimatedProgress active={requesting} expectedSeconds={30} label="AI 면접관이 답변을 읽고 첨삭하는 중" />
      {aiStatus && <span className="muted small"> 남은 AI 사용량 {formatUsd(aiStatus.budget.remainingUsd)} / {formatUsd(aiStatus.budget.budgetUsd)}</span>}
      <p className="muted small">답변은 AI 분석을 위해 Anthropic(미국)으로 전송됩니다. 이메일·전화번호처럼 보이는 값은 가린 뒤 보냅니다.</p>
      {errorText && <p className="error-text">{errorText}</p>}
    </section>
  )
}

function FeedbackList({ title, items, tone }: { title: string; items: string[]; tone: 'good' | 'weak' }) {
  if (items.length === 0) return null
  return (
    <>
      <h4>{title}</h4>
      <ul className={`feedback-list feedback-${tone}`}>
        {items.map((item) => <li key={item}>{item}</li>)}
      </ul>
    </>
  )
}
