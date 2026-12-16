import { useEffect, useRef, useState } from 'react'

/**
 * 로딩바.
 * - value 가 있으면 그만큼 채운다 (0~100).
 * - value 가 없으면 끝을 모르는 작업이라 막대가 좌우로 오가는 모양으로 "일하는 중"만 알린다.
 * 화면 읽기 프로그램도 읽을 수 있게 role="progressbar" 와 현재 값을 단다.
 */
export function ProgressBar({ value, label, detail }: { value?: number; label?: string; detail?: string }) {
  const determinate = typeof value === 'number'
  const percent = determinate ? Math.max(0, Math.min(100, Math.round(value))) : undefined
  return (
    <div className="progress-block">
      {(label || determinate) && (
        <div className="progress-caption">
          <span>{label}</span>
          {determinate && <span className="progress-percent">{percent}%</span>}
        </div>
      )}
      <div className={`progress-track ${determinate ? '' : 'progress-indeterminate'}`}
           role="progressbar" aria-label={label ?? '진행 중'} aria-valuemin={0} aria-valuemax={100} aria-valuenow={percent}>
        <div className="progress-fill" style={determinate ? { width: `${percent}%` } : undefined} />
      </div>
      {detail && <p className="muted small progress-detail">{detail}</p>}
    </div>
  )
}

/** 페이지를 불러오는 동안 보여 주는 얇은 로딩바 */
export function PageLoading({ text = '불러오는 중…' }: { text?: string }) {
  return (
    <div className="page-loading">
      <ProgressBar />
      <p className="muted small">{text}</p>
    </div>
  )
}

/**
 * 서버가 진행률을 알려 주지 않는 작업(AI 첨삭·학습 계획 등)의 "예상" 진행률.
 *
 * 보통 걸리는 시간(expectedSeconds)을 기준으로 처음엔 빠르게, 끝에 갈수록 천천히 차오르다가 95%에서 멈춘다.
 * 실제로 끝나면(active 가 false 가 되면) 100%를 잠깐 보여 준다. 실제 진행률이 아니므로 화면에는 "예상"이라고 적는다.
 *
 * @returns null 이면 보여 줄 것 없음, 아니면 { percent, elapsedSeconds }
 */
export function useEstimatedProgress(active: boolean, expectedSeconds: number) {
  const [state, setState] = useState<{ percent: number; elapsedSeconds: number } | null>(null)
  const startedAtRef = useRef<number | null>(null)

  useEffect(() => {
    if (active) {
      startedAtRef.current = Date.now()
      setState({ percent: 0, elapsedSeconds: 0 })
      const timer = window.setInterval(() => {
        const elapsedSeconds = (Date.now() - (startedAtRef.current ?? Date.now())) / 1000
        // 1 - e^(-t/τ): 보통 걸리는 시간에 약 85%, 그 뒤로는 점점 느려진다
        const percent = Math.min(95, 100 * (1 - Math.exp((-2 * elapsedSeconds) / expectedSeconds)))
        setState({ percent, elapsedSeconds: Math.floor(elapsedSeconds) })
      }, 200)
      return () => window.clearInterval(timer)
    }
    if (startedAtRef.current !== null) {
      // 방금 끝났다: 100%를 잠깐 보여 주고 감춘다
      startedAtRef.current = null
      setState((previous) => previous && { ...previous, percent: 100 })
      const hideTimer = window.setTimeout(() => setState(null), 500)
      return () => window.clearTimeout(hideTimer)
    }
  }, [active, expectedSeconds])

  return state
}

/** 예상 진행률 로딩바: 버튼 아래에 붙여 쓴다 */
export function EstimatedProgress({ active, expectedSeconds, label }: { active: boolean; expectedSeconds: number; label: string }) {
  const progress = useEstimatedProgress(active, expectedSeconds)
  if (!progress) return null
  return (
    <ProgressBar value={progress.percent} label={label}
                 detail={`예상 진행률 · ${progress.elapsedSeconds}초 경과 · 보통 ${expectedSeconds}초 안팎 걸려요`} />
  )
}
