import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import { formatUsd } from '../api/format'
import type { AiStatus } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { PageLoading } from '../components/ProgressBar'

/** 내 계정: AI 사용량 확인, 개인정보 안내, 회원 탈퇴 */
export function AccountPage() {
  const { member, deleteAccount } = useAuth()
  const navigate = useNavigate()
  const [aiStatus, setAiStatus] = useState<AiStatus | null>(null)
  const [password, setPassword] = useState('')
  const [confirmed, setConfirmed] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<AiStatus>('/api/ai/status').then(setAiStatus).catch(() => undefined)
  }, [])

  const handleDelete = async (event: FormEvent) => {
    event.preventDefault()
    setDeleting(true)
    setErrorText('')
    try {
      await deleteAccount(password)
      navigate('/login', { replace: true })
    } catch (error) {
      setErrorText(errorMessage(error))
      setDeleting(false)
    }
  }

  const budget = aiStatus?.budget
  const usedPercent = budget && budget.budgetUsd > 0 ? Math.min(100, Math.round((budget.usedUsd / budget.budgetUsd) * 100)) : 0

  return (
    <div>
      <h1>내 계정</h1>

      <section className="card">
        <h2>계정 정보</h2>
        <p>아이디 <strong>{member?.loginId}</strong> · 닉네임 <strong>{member?.nickname}</strong></p>
        <p className="muted small">로그아웃하면 이 기기뿐 아니라 다른 기기에 남은 로그인도 함께 끊깁니다.</p>
      </section>

      <section className="card">
        <h2>AI 사용량</h2>
        {budget ? (
          <>
            <p>
              {formatUsd(budget.usedUsd)} 사용 / {formatUsd(budget.budgetUsd)} 중 <strong>{formatUsd(budget.remainingUsd)}</strong> 남음
              {budget.period === 'MONTHLY' ? ' (매달 1일에 다시 채워집니다)' : ' (계정당 한도)'}
            </p>
            <div className="usage-bar" role="progressbar" aria-valuenow={usedPercent} aria-valuemin={0} aria-valuemax={100}>
              <div style={{ width: `${usedPercent}%` }} />
            </div>
            <p className="muted small">
              AI 첨삭·학습 계획·회사 분석에 실제로 쓴 토큰과 웹 검색 횟수로 계산합니다.
              첨삭은 보통 몇 센트, 회사 분석은 웹 검색이 들어가 수십 센트가 듭니다. 한도를 다 쓰면 AI 기능만 멈추고 나머지는 그대로 쓸 수 있습니다.
            </p>
          </>
        ) : (
          <PageLoading />
        )}
      </section>

      <section className="card">
        <h2>개인정보</h2>
        <p className="muted small">
          AI 첨삭·회사 분석을 요청하면 답변과 입력한 글이 분석을 위해 Anthropic(미국)으로 전송됩니다.
          이메일·전화번호·주민등록번호처럼 보이는 값은 자동으로 가린 뒤 보냅니다. 자세한 내용은 <Link to="/privacy">개인정보 처리방침</Link>을 보세요.
        </p>
      </section>

      <section className="card danger-zone">
        <h2>회원 탈퇴</h2>
        <p className="muted small">답변 기록, AI 첨삭, 면접 세션, 복습 일정, 학습 계획, 회사 분석이 모두 즉시 삭제되며 되돌릴 수 없습니다.</p>
        <form onSubmit={handleDelete}>
          <label>비밀번호 확인
            <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="current-password" required />
          </label>
          <label className="consent">
            <input type="checkbox" checked={confirmed} onChange={(event) => setConfirmed(event.target.checked)} />
            <span>모든 기록이 삭제된다는 것을 이해했습니다.</span>
          </label>
          {errorText && <p className="error-text">{errorText}</p>}
          <button className="danger" disabled={!confirmed || deleting}>{deleting ? '삭제 중…' : '탈퇴하고 모든 기록 삭제'}</button>
        </form>
      </section>
    </div>
  )
}
