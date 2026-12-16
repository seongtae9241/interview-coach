import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { errorMessage } from '../api/client'
import { useAuth } from '../auth/AuthContext'

/** 로그인 / 회원가입을 한 화면에서 탭으로 전환 */
export function LoginPage() {
  const { member, login, signUp } = useAuth()
  const navigate = useNavigate()
  const [signUpMode, setSignUpMode] = useState(false)
  const [loginId, setLoginId] = useState('')
  const [password, setPassword] = useState('')
  const [nickname, setNickname] = useState('')
  const [agreePrivacy, setAgreePrivacy] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [errorText, setErrorText] = useState('')

  if (member) return <Navigate to="/" replace />

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setSubmitting(true)
    setErrorText('')
    try {
      if (signUpMode) {
        await signUp(loginId.trim(), password, nickname.trim(), agreePrivacy)
      } else {
        await login(loginId.trim(), password)
      }
      navigate('/')
    } catch (error) {
      setErrorText(errorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="auth-page">
      <div className="auth-intro">
        <h1>면접 코치</h1>
        <p>면접관이 묻는 그대로 질문하고, 처음엔 객관식으로 떠올리고 다음엔 말로 설명하게 해서 기억에 남게 만드는 개발자 기술면접 훈련.</p>
        <ul>
          <li>Java · Spring · JPA · DB · 네트워크 · OS · 보안 · HTML·CSS · TS · React · AI 활용 · 프로젝트 등 1108문항</li>
          <li>객관식 → 주관식 → 간격 반복 복습</li>
          <li>AI 면접관 첨삭과 약점 분석</li>
        </ul>
      </div>
      <form className="card auth-card" onSubmit={handleSubmit}>
        <div className="tabs">
          <button type="button" className={!signUpMode ? 'active' : ''} onClick={() => setSignUpMode(false)}>로그인</button>
          <button type="button" className={signUpMode ? 'active' : ''} onClick={() => setSignUpMode(true)}>회원가입</button>
        </div>
        <label>아이디
          <input value={loginId} onChange={(event) => setLoginId(event.target.value)} autoComplete="username"
                 placeholder="영문 소문자·숫자 4~20자" required />
        </label>
        <label>비밀번호
          <input type="password" value={password} onChange={(event) => setPassword(event.target.value)}
                 autoComplete={signUpMode ? 'new-password' : 'current-password'} placeholder="영문·숫자 포함 8자 이상" required />
        </label>
        {signUpMode && (
          <>
            <label>닉네임
              <input value={nickname} onChange={(event) => setNickname(event.target.value)} maxLength={20} required />
            </label>
            <label className="consent">
              <input type="checkbox" checked={agreePrivacy} onChange={(event) => setAgreePrivacy(event.target.checked)} required />
              <span>
                <Link to="/privacy" target="_blank" rel="noopener">개인정보 처리방침</Link>에 동의합니다.
                AI 첨삭·회사 분석을 요청하면 답변 내용이 분석을 위해 미국의 Anthropic 으로 전송됩니다.
              </span>
            </label>
          </>
        )}
        {errorText && <p className="error-text">{errorText}</p>}
        <button className="primary wide" disabled={submitting}>{submitting ? '처리 중…' : signUpMode ? '가입하고 시작하기' : '로그인'}</button>
      </form>
    </div>
  )
}
