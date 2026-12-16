import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

/** 로그인 후 모든 화면의 공통 틀: 상단 메뉴 + 본문 */
export function Layout() {
  const { member, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <div className="app-shell">
      <header className="top-bar">
        <NavLink to="/" className="brand">면접 코치</NavLink>
        <nav className="main-nav">
          <NavLink to="/" end>홈</NavLink>
          <NavLink to="/interview/new">모의 면접</NavLink>
          <NavLink to="/executive">임원 면접</NavLink>
          <NavLink to="/company">회사 분석</NavLink>
          <NavLink to="/history">답변 기록</NavLink>
          <NavLink to="/wrong-answers">오답 노트</NavLink>
          <NavLink to="/report">약점 분석</NavLink>
          <NavLink to="/questions">질문 은행</NavLink>
        </nav>
        <div className="member-area">
          <NavLink to="/account" className="nickname">{member?.nickname}님</NavLink>
          <button className="link-button" onClick={handleLogout}>로그아웃</button>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </div>
  )
}
