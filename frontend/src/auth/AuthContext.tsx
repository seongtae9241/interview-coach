import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api } from '../api/client'
import type { Member } from '../api/types'

/**
 * 로그인 상태를 앱 전체에 공유한다.
 * 토큰은 HttpOnly 쿠키에 있어 직접 볼 수 없으므로, /api/auth/me 가 성공하면 "로그인됨"으로 판단한다.
 */
interface AuthState {
  member: Member | null
  checking: boolean
  login: (loginId: string, password: string) => Promise<void>
  signUp: (loginId: string, password: string, nickname: string, agreePrivacy: boolean) => Promise<void>
  logout: () => Promise<void>
  /** 탈퇴: 서버가 기록을 지우고 쿠키를 만료시키면 화면의 로그인 상태도 비운다 */
  deleteAccount: (password: string) => Promise<void>
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [member, setMember] = useState<Member | null>(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    api.get<Member>('/api/auth/me')
      .then(setMember)
      .catch(() => setMember(null))
      .finally(() => setChecking(false))
  }, [])

  const login = useCallback(async (loginId: string, password: string) => {
    setMember(await api.post<Member>('/api/auth/login', { loginId, password }))
  }, [])

  const signUp = useCallback(async (loginId: string, password: string, nickname: string, agreePrivacy: boolean) => {
    setMember(await api.post<Member>('/api/auth/signup', { loginId, password, nickname, agreePrivacy }))
  }, [])

  const logout = useCallback(async () => {
    await api.post<void>('/api/auth/logout')
    setMember(null)
  }, [])

  const deleteAccount = useCallback(async (password: string) => {
    await api.delete<void>('/api/auth/me', { password })
    setMember(null)
  }, [])

  return <AuthContext.Provider value={{ member, checking, login, signUp, logout, deleteAccount }}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const authState = useContext(AuthContext)
  if (!authState) {
    throw new Error('useAuth 는 AuthProvider 안에서만 쓸 수 있습니다.')
  }
  return authState
}
