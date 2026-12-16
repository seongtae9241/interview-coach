import type { ReactNode } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { Layout } from './components/Layout'
import { AnswerDetailPage } from './pages/AnswerDetailPage'
import { CompanyResearchPage } from './pages/CompanyResearchPage'
import { DashboardPage } from './pages/DashboardPage'
import { ExecutiveListPage } from './pages/ExecutiveListPage'
import { ExecutiveRoomPage } from './pages/ExecutiveRoomPage'
import { ExecutiveSetupPage } from './pages/ExecutiveSetupPage'
import { HistoryPage } from './pages/HistoryPage'
import { InterviewRoomPage } from './pages/InterviewRoomPage'
import { InterviewSetupPage } from './pages/InterviewSetupPage'
import { AccountPage } from './pages/AccountPage'
import { LoginPage } from './pages/LoginPage'
import { PrivacyPage } from './pages/PrivacyPage'
import { QuestionBankPage } from './pages/QuestionBankPage'
import { WrongAnswerNotePage } from './pages/WrongAnswerNotePage'
import { ReportPage } from './pages/ReportPage'
import { SessionSummaryPage } from './pages/SessionSummaryPage'

/** 로그인하지 않았으면 로그인 화면으로 보낸다 (실제 권한 검사는 서버가 한다. 여기서는 화면 이동만) */
function RequireLogin({ children }: { children: ReactNode }) {
  const { member, checking } = useAuth()
  if (checking) return <p className="muted page">확인 중…</p>
  return member ? children : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/privacy" element={<PrivacyPage />} />
          <Route element={<RequireLogin><Layout /></RequireLogin>}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/interview/new" element={<InterviewSetupPage />} />
            <Route path="/interview/:sessionId" element={<InterviewRoomPage />} />
            <Route path="/interview/:sessionId/summary" element={<SessionSummaryPage />} />
            <Route path="/history" element={<HistoryPage />} />
            <Route path="/history/:answerRecordId" element={<AnswerDetailPage />} />
            <Route path="/report" element={<ReportPage />} />
            <Route path="/wrong-answers" element={<WrongAnswerNotePage />} />
            <Route path="/questions" element={<QuestionBankPage />} />
            <Route path="/executive" element={<ExecutiveListPage />} />
            <Route path="/executive/new" element={<ExecutiveSetupPage />} />
            <Route path="/executive/:interviewId" element={<ExecutiveRoomPage />} />
            <Route path="/company" element={<CompanyResearchPage />} />
            <Route path="/company/:researchId" element={<CompanyResearchPage />} />
            <Route path="/account" element={<AccountPage />} />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  )
}
