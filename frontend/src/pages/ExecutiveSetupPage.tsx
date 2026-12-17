import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import { formatUsd } from '../api/format'
import type { AiStatus, CompanyResearchListItem, ExecutiveFeedbackMode, ExecutiveInterview } from '../api/types'
import { EstimatedProgress } from '../components/ProgressBar'
import { PRESSURE_LABELS } from './executiveLabels'

/** 답변 평가 한 번의 대략 비용 (달러). 실제 비용은 답변 길이와 대화 길이에 따라 다르다 */
const ESTIMATED_COST_PER_ANSWER_USD = 0.09
const ESTIMATED_REPORT_COST_USD = 0.15
/** 질문 수는 면접관이 평가 근거를 보고 정한다. 비용 안내용으로 보통 답하게 되는 범위 */
const TYPICAL_ANSWERS = { min: 8, max: 15 }

/**
 * 임원 면접 설정: 회사·직무·내 배경, 회사 분석 연결, 피드백 방식, 압박 강도.
 * 질문 수는 고르지 않는다 — 면접관이 평가에 필요한 근거가 모일 때까지 묻고 스스로 마무리한다.
 */
export function ExecutiveSetupPage() {
  const navigate = useNavigate()
  const [companyName, setCompanyName] = useState('')
  const [positionName, setPositionName] = useState('')
  const [background, setBackground] = useState('')
  const [companyResearchId, setCompanyResearchId] = useState<number | ''>('')
  const [feedbackMode, setFeedbackMode] = useState<ExecutiveFeedbackMode>('IMMEDIATE')
  const [pressureLevel, setPressureLevel] = useState(2)
  const [researches, setResearches] = useState<CompanyResearchListItem[]>([])
  const [aiStatus, setAiStatus] = useState<AiStatus | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<CompanyResearchListItem[]>('/api/company-research')
      .then((list) => setResearches(list.filter((research) => research.status === 'DONE')))
      .catch(() => setResearches([]))
    api.get<AiStatus>('/api/ai/status').then(setAiStatus).catch(() => undefined)
  }, [])

  /** 회사 분석을 고르면 회사 이름·직무를 채워 준다 */
  const handleResearchChange = (value: string) => {
    const selectedId = value ? Number(value) : ''
    setCompanyResearchId(selectedId)
    const selected = researches.find((research) => research.researchId === selectedId)
    if (selected) {
      setCompanyName(selected.companyName)
      if (selected.positionName) setPositionName(selected.positionName)
    }
  }

  // 면접 길이는 답변에 따라 달라지므로 보통 범위로 안내한다. 사용량 경고는 긴 쪽 기준
  const minCost = TYPICAL_ANSWERS.min * ESTIMATED_COST_PER_ANSWER_USD + ESTIMATED_REPORT_COST_USD
  const expectedCost = TYPICAL_ANSWERS.max * ESTIMATED_COST_PER_ANSWER_USD + ESTIMATED_REPORT_COST_USD

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    if (!companyName.trim()) {
      setErrorText('지원 회사를 입력해 주세요.')
      return
    }
    setSubmitting(true)
    setErrorText('')
    try {
      const interview = await api.post<ExecutiveInterview>('/api/executive-interviews', {
        companyName, positionName, background,
        companyResearchId: companyResearchId === '' ? null : companyResearchId,
        feedbackMode, pressureLevel,
      })
      navigate(`/executive/${interview.interviewId}`)
    } catch (error) {
      setErrorText(errorMessage(error))
      setSubmitting(false)
    }
  }

  return (
    <>
      <h1>임원 면접 준비</h1>
      <form onSubmit={handleSubmit}>
        <section className="card">
          <h2>어디에 지원하나요?</h2>
          {researches.length > 0 && (
            <label>
              회사 분석 결과 연결 (선택: 회사 사업·제품·공고를 질문과 평가에 반영)
              <select value={companyResearchId} onChange={(event) => handleResearchChange(event.target.value)}>
                <option value="">연결하지 않음</option>
                {researches.map((research) => (
                  <option key={research.researchId} value={research.researchId}>
                    {research.companyName}{research.positionName ? ` · ${research.positionName}` : ''}
                  </option>
                ))}
              </select>
            </label>
          )}
          <label>
            지원 회사 (필수)
            <input value={companyName} onChange={(event) => setCompanyName(event.target.value)} maxLength={60} placeholder="예: 케이사인" />
          </label>
          <label>
            지원 직무 (선택)
            <input value={positionName} onChange={(event) => setPositionName(event.target.value)} maxLength={60} placeholder="예: 백엔드 개발" />
          </label>
          <label>
            내 배경 (선택: 경력·프로젝트·강점. 개선 답변 예시는 여기와 실제 답변에 있는 사실만 씁니다)
            <textarea value={background} onChange={(event) => setBackground(event.target.value)} maxLength={3000} rows={5}
                      placeholder="예: 신입 백엔드. 팀 프로젝트로 예약 서비스(Spring Boot, JPA) 개발, 조회 API 응답 시간 개선 경험..." />
          </label>
          <p className="muted small">연락처·이메일처럼 보이는 값은 저장과 AI 전송 전에 자동으로 가려집니다.</p>
        </section>

        <section className="card">
          <h2>면접 방식</h2>
          <div className="chip-row" role="radiogroup" aria-label="피드백 방식">
            <button type="button" className={`chip ${feedbackMode === 'IMMEDIATE' ? 'chip-on' : ''}`} aria-pressed={feedbackMode === 'IMMEDIATE'}
                    onClick={() => setFeedbackMode('IMMEDIATE')}>즉시 피드백 (연습)</button>
            <button type="button" className={`chip ${feedbackMode === 'AFTER_INTERVIEW' ? 'chip-on' : ''}`} aria-pressed={feedbackMode === 'AFTER_INTERVIEW'}
                    onClick={() => setFeedbackMode('AFTER_INTERVIEW')}>실전 모드</button>
          </div>
          <p className="muted small">
            {feedbackMode === 'IMMEDIATE'
              ? '답할 때마다 점수·좋았던 점·고칠 점을 바로 보여 주고, 같은 질문에 3번까지 다시 답할 수 있습니다.'
              : '실제 면접처럼 중간 평가 없이 끝까지 진행하고, 끝난 뒤 모든 평가를 한꺼번에 보여 줍니다. 다시 답하기는 없습니다.'}
          </p>

          <h4>압박 강도</h4>
          <div className="chip-row">
            {[1, 2, 3].map((level) => (
              <button key={level} type="button" className={`chip ${pressureLevel === level ? 'chip-on' : ''}`} aria-pressed={pressureLevel === level}
                      onClick={() => setPressureLevel(level)}>{PRESSURE_LABELS[level].name}</button>
            ))}
          </div>
          <p className="muted small">{PRESSURE_LABELS[pressureLevel].description}</p>

          <p className="muted small">
            질문 수는 정해져 있지 않습니다. 면접관이 직무 이해·문제 해결·경험의 신뢰성·본인 기여·책임감·협업·가치관·지원 동기·성장·일관성
            10개 영역의 판단 근거가 모일 때까지 묻고, 충분하면 마무리 질문 뒤에 끝냅니다. 잘 답하면 꼬리 질문 없이 넘어갑니다.
          </p>
        </section>

        <section className="card exec-cost-card">
          <h2>AI 사용량</h2>
          <p className="small">
            답변 평가 1번에 보통 {formatUsd(ESTIMATED_COST_PER_ANSWER_USD)} 안팎, 면접 1회에 대략 <strong>{formatUsd(minCost)}~{formatUsd(expectedCost)}</strong> 정도 듭니다
            (보통 답변 {TYPICAL_ANSWERS.min}~{TYPICAL_ANSWERS.max}번 + 종합 평가 기준, 다시 답하기는 별도).
          </p>
          {aiStatus && (
            <p className="small">
              남은 AI 사용량: <strong>{formatUsd(aiStatus.budget.remainingUsd)}</strong> / {formatUsd(aiStatus.budget.budgetUsd)}
              {aiStatus.budget.period === 'MONTHLY' ? ' (매달 1일 다시 채워짐)' : ''}
            </p>
          )}
          {aiStatus && aiStatus.budget.remainingUsd < expectedCost && (
            <p className="error-text small">남은 사용량이 긴 면접의 예상 비용보다 적어 도중에 평가가 멈출 수 있습니다. 멈추면 그때까지 답한 내용의 점수는 받을 수 있습니다.</p>
          )}
          {aiStatus && !aiStatus.available && <p className="error-text small">지금은 AI 기능이 꺼져 있어 임원 면접을 시작할 수 없습니다.</p>}
        </section>

        {errorText && <p className="error-text">{errorText}</p>}
        <button type="submit" className="primary wide" disabled={submitting}>{submitting ? '면접실 준비 중…' : '면접 시작'}</button>
        <EstimatedProgress active={submitting} expectedSeconds={3} label="면접실 준비" />
        <p className="muted small"><Link to="/executive">← 임원 면접 기록으로</Link></p>
      </form>
    </>
  )
}
