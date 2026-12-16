import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { CompanyResearch, CompanyResearchListItem, CompanyResearchProgress, InterviewSession } from '../api/types'
import { EstimatedProgress, PageLoading, ProgressBar } from '../components/ProgressBar'

/** 조사 중일 때 결과를 다시 물어보는 간격 */
const POLL_INTERVAL_MS = 2500
/** 정리 단계에서 보통 받는 글자 수 (정리 단계 진행률 계산용 대략값) */
const TYPICAL_SUMMARY_CHARS = 9000

/**
 * 회사 분석 진행률(%). 서버가 알려 준 실제 진행으로 계산한다.
 * 1단계 준비 0~5% · 2단계 웹 조사 5~65% (웹 검색 횟수 / 최대 횟수) · 3단계 정리 65~97% (받은 글자 수 / 보통 분량).
 * 검색을 최대 횟수까지 다 하지 않고 끝내는 경우도 있어서, 단계가 넘어가면 그 단계의 시작 값으로 바로 올라간다.
 * 끝(100%)은 결과가 저장됐을 때만 찍는다.
 */
function researchPercent(progress: CompanyResearchProgress | null): number {
  if (!progress) return 2
  if (progress.step <= 1) return 3
  if (progress.step === 2) return 5 + 60 * Math.min(1, progress.searchCount / Math.max(1, progress.maxSearches))
  return 65 + 32 * Math.min(1, progress.summaryChars / TYPICAL_SUMMARY_CHARS)
}

/** 진행 단계 이름 (서버 CompanyResearchProgressTracker 의 1~3단계와 같은 순서) */
const RESEARCH_STEPS = ['조사 준비', '웹 조사', '면접 자료 정리']
const INTERVIEW_QUESTION_COUNTS = [10, 20, 30, 50]

/**
 * 회사 분석: 회사 이름을 넣으면 AI 가 웹을 조사해 회사 정보·공고 요건·준비할 면접 분야·예상 질문을 정리해 준다.
 * 조사에 1~3분이 걸려서, 요청 후에는 결과 화면(/company/:researchId)으로 옮겨 몇 초마다 상태를 다시 조회한다.
 */
export function CompanyResearchPage() {
  const { researchId } = useParams()
  return researchId ? <CompanyResearchResultView researchId={researchId} /> : <CompanyResearchForm />
}

function CompanyResearchForm() {
  const navigate = useNavigate()
  const [companyName, setCompanyName] = useState('')
  const [positionName, setPositionName] = useState('')
  const [jobPosting, setJobPosting] = useState('')
  const [myExperience, setMyExperience] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [errorText, setErrorText] = useState('')
  const [pastResearches, setPastResearches] = useState<CompanyResearchListItem[]>([])

  useEffect(() => {
    api.get<CompanyResearchListItem[]>('/api/company-research').then(setPastResearches).catch(() => setPastResearches([]))
  }, [])

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    if (!companyName.trim()) {
      setErrorText('회사 이름을 입력해 주세요.')
      return
    }
    setSubmitting(true)
    setErrorText('')
    try {
      const accepted = await api.post<CompanyResearch>('/api/company-research', { companyName, positionName, jobPosting, myExperience })
      navigate(`/company/${accepted.researchId}`)
    } catch (error) {
      setErrorText(errorMessage(error))
      setSubmitting(false)
    }
  }

  return (
    <>
      <h1>회사 분석</h1>
      <section className="card">
        <p className="muted small">
          회사 이름을 넣으면 AI 가 웹에서 회사 정보·채용 공고·최근 소식을 찾아, 면접에서 준비할 분야와 예상 질문을 정리해 드립니다.
          조사에 1~3분이 걸리고, 하루 5번까지 할 수 있습니다.
        </p>
        <form onSubmit={handleSubmit}>
          <label>
            회사 이름 (필수)
            <input value={companyName} onChange={(event) => setCompanyName(event.target.value)} maxLength={60} placeholder="예: 에이텐시스템" />
          </label>
          <label>
            지원 직무 (선택)
            <input value={positionName} onChange={(event) => setPositionName(event.target.value)} maxLength={60} placeholder="예: 백엔드 개발, 프론트엔드" />
          </label>
          <label>
            채용 공고 붙여넣기 (선택: 넣으면 같은 이름의 다른 회사와 헷갈리지 않고, 요건을 정확히 반영합니다)
            <textarea value={jobPosting} onChange={(event) => setJobPosting(event.target.value)} maxLength={8000} rows={5} placeholder="공고의 담당 업무·자격 요건·우대 사항을 복사해 붙여 넣으세요" />
          </label>
          <label>
            내 경험 요약 (선택: 넣으면 회사 요구와 내 경험을 연결해 드립니다)
            <textarea value={myExperience} onChange={(event) => setMyExperience(event.target.value)} maxLength={4000} rows={5} placeholder="예: React·TypeScript 화면과 Spring Boot API 개발 3년, 예약 관리 화면, JWT 로그인..." />
          </label>
          {errorText && <p className="error-text">{errorText}</p>}
          <button type="submit" className="primary" disabled={submitting}>{submitting ? '요청 중…' : '회사 분석 시작'}</button>
        </form>
      </section>

      {pastResearches.length > 0 && (
        <section className="card">
          <h2>지난 분석</h2>
          <ul className="plain-list">
            {pastResearches.map((pastResearch) => (
              <li key={pastResearch.researchId}>
                <Link to={`/company/${pastResearch.researchId}`}>{pastResearch.companyName}</Link>
                {pastResearch.positionName && <span className="muted small"> · {pastResearch.positionName}</span>}
                <span className="muted small"> · {formatDateTime(pastResearch.createdAt)} · {statusLabel(pastResearch.status)}</span>
              </li>
            ))}
          </ul>
        </section>
      )}
    </>
  )
}

function CompanyResearchResultView({ researchId }: { researchId: string }) {
  const [research, setResearch] = useState<CompanyResearch | null>(null)
  const [errorText, setErrorText] = useState('')

  const loadResearch = useCallback(async () => {
    try {
      setResearch(await api.get<CompanyResearch>(`/api/company-research/${researchId}`))
    } catch (error) {
      setErrorText(errorMessage(error))
    }
  }, [researchId])

  useEffect(() => {
    loadResearch()
  }, [loadResearch])

  // 조사 중이면 몇 초마다 다시 조회한다 (끝나면 멈춤)
  useEffect(() => {
    if (research?.status !== 'PENDING') return
    const pollTimer = window.setInterval(loadResearch, POLL_INTERVAL_MS)
    return () => window.clearInterval(pollTimer)
  }, [research?.status, loadResearch])

  if (errorText && !research) return <p className="error-text">{errorText}</p>
  if (!research) return <PageLoading />

  return (
    <>
      <p><Link to="/company">← 회사 분석</Link></p>
      <h1>{research.result?.companyName ?? research.companyName} 면접 준비</h1>
      {research.positionName && <p className="muted">지원 직무: {research.positionName}</p>}

      {research.status === 'PENDING' && <PendingNotice createdAt={research.createdAt} progress={research.progress} />}
      {research.status === 'FAILED' && (
        <section className="card">
          <p className="error-text">{research.failureReason ?? '분석하지 못했습니다.'}</p>
          <Link to="/company" className="button">다시 요청하기</Link>
        </section>
      )}
      {research.status === 'DONE' && research.result && <ResearchReport research={research} />}
    </>
  )
}

/**
 * 조사 중 로딩 화면: 지금 몇 단계인지, 바로 지금 무엇을 하는지, 지금까지 한 일을 보여 준다.
 * 내용은 서버가 AI 응답을 스트리밍으로 받으며 실제로 본 사건(검색어·읽은 페이지·정리한 분량)이라, 멈춘 것처럼 보여도
 * 기록이 늘어나는지로 일하고 있는지 알 수 있다. 진행 정보가 없으면(서버 재시작 직후 등) 경과 시간만 보여 준다.
 */
function PendingNotice({ createdAt, progress }: { createdAt: string; progress: CompanyResearchProgress | null }) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const clockTimer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(clockTimer)
  }, [])
  const elapsedSeconds = Math.max(0, Math.round((now - new Date(createdAt).getTime()) / 1000))
  const elapsedText = elapsedSeconds >= 60 ? `${Math.floor(elapsedSeconds / 60)}분 ${elapsedSeconds % 60}초` : `${elapsedSeconds}초`
  const currentStep = progress?.step ?? 1
  const recentActivities = (progress?.activities ?? []).slice(-6).reverse() // 최신이 위로
  // 진행률은 뒤로 가지 않게 지금까지의 최댓값을 쓴다 (폴링 응답 순서가 뒤바뀌어도 막대가 줄지 않게)
  const highestPercentRef = useRef(0)
  highestPercentRef.current = Math.max(highestPercentRef.current, researchPercent(progress))

  return (
    <section className="card research-progress" aria-busy="true">
      <ol className="progress-steps">
        {RESEARCH_STEPS.map((stepName, index) => {
          const stepNumber = index + 1
          const stepState = stepNumber < currentStep ? 'done' : stepNumber === currentStep ? 'current' : 'upcoming'
          return (
            <li key={stepName} className={`progress-step step-${stepState}`}>
              <span className="step-dot" aria-hidden="true">{stepState === 'done' ? '✓' : stepNumber}</span>
              <span className="step-name">{stepName}</span>
            </li>
          )
        })}
      </ol>

      <ProgressBar value={highestPercentRef.current} label="회사 분석 진행률"
                   detail="웹 검색 횟수와 정리한 분량으로 계산한 진행률이에요. 검색을 일찍 끝내면 정리 단계로 바로 넘어갑니다." />

      <div className="progress-now">
        <span className="spinner" aria-hidden="true" />
        <div>
          <p className="lead">{progress?.stepLabel ?? '웹에서 회사 정보와 채용 공고를 찾고 있습니다'}<span className="muted"> · {elapsedText}</span></p>
          <p className="current-action" aria-live="polite">{progress?.currentAction ?? 'AI 가 일하고 있어요'}</p>
        </div>
      </div>

      {progress && (
        <div className="progress-stats">
          <span className="badge badge-muted">웹 검색 {progress.searchCount} / {progress.maxSearches}회</span>
          <span className="badge badge-muted">읽은 페이지 {progress.pageReadCount}개</span>
          {progress.step >= 3 && <span className="badge badge-muted">정리한 분량 {progress.summaryChars.toLocaleString('ko-KR')}자</span>}
        </div>
      )}

      {recentActivities.length > 0 && (
        <ul className="activity-log">
          {recentActivities.map((activity, index) => (
            <li key={`${activity.at}-${index}`} className={index === 0 ? 'activity-latest' : ''}>
              <time className="muted small">{new Date(activity.at).toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit', second: '2-digit' })}</time>
              <span>{activity.text}</span>
            </li>
          ))}
        </ul>
      )}

      <p className="muted small">보통 1~3분 걸립니다. 웹 검색은 최대 {progress?.maxSearches ?? 12}회까지 하고, 그 뒤 면접 준비 자료로 정리합니다.
        이 화면을 벗어나도 조사는 계속되고, 회사 분석 화면의 "지난 분석"에서 다시 볼 수 있습니다.</p>
    </section>
  )
}

function ResearchReport({ research }: { research: CompanyResearch }) {
  const result = research.result!
  const navigate = useNavigate()
  const [selectedCategories, setSelectedCategories] = useState<string[]>(() =>
    research.recommendedCategories.filter((recommended) => recommended.questionCount > 0).map((recommended) => recommended.category))
  const [questionCount, setQuestionCount] = useState(20)
  const [starting, setStarting] = useState(false)
  const [startErrorText, setStartErrorText] = useState('')

  const toggleCategory = (category: string) => {
    setSelectedCategories((current) => current.includes(category) ? current.filter((selected) => selected !== category) : [...current, category])
  }

  const startInterview = async () => {
    setStarting(true)
    setStartErrorText('')
    try {
      const openedSession = await api.post<InterviewSession>('/api/interviews', { categories: selectedCategories, questionCount })
      navigate(`/interview/${openedSession.sessionId}`)
    } catch (error) {
      setStartErrorText(errorMessage(error))
      setStarting(false)
    }
  }

  return (
    <>
      <section className="card">
        <h2>회사 한눈에</h2>
        <p className="lead">{result.oneLineSummary}</p>
        {result.companyFacts.length > 0 && (
          <table className="data-table">
            <tbody>
              {result.companyFacts.map((fact) => <tr key={fact.label}><th>{fact.label}</th><td>{fact.value}</td></tr>)}
            </tbody>
          </table>
        )}
        {result.recentNews.length > 0 && <><h4>최근 소식</h4><BulletList items={result.recentNews} /></>}
      </section>

      {result.products.length > 0 && (
        <section className="card">
          <h2>제품·서비스 (면접 전에 꼭 이해하고 갈 것)</h2>
          <ul>{result.products.map((product) => <li key={product.name}><strong>{product.name}</strong> — {product.description}</li>)}</ul>
        </section>
      )}

      {(result.jobDuties.length + result.requirements.length + result.preferred.length + result.techStack.length) > 0 && (
        <section className="card">
          <h2>공고가 원하는 사람</h2>
          <TitledList title="하는 일" items={result.jobDuties} />
          <TitledList title="자격 요건" items={result.requirements} />
          <TitledList title="우대 사항" items={result.preferred} />
          {result.techStack.length > 0 && (
            <>
              <h4>기술 스택</h4>
              <div className="keyword-row">{result.techStack.map((tech) => <span key={tech} className="badge">{tech}</span>)}</div>
            </>
          )}
          {result.hiringProcess.length > 0 && <><h4>전형</h4><p>{result.hiringProcess.join(' → ')}</p></>}
        </section>
      )}

      <section className="card">
        <h2>준비할 면접 분야</h2>
        {research.recommendedCategories.length === 0 && <p className="muted">추천 분야를 정하지 못했습니다. 모의 면접 화면에서 직접 골라 주세요.</p>}
        <ol>
          {research.recommendedCategories.map((recommended) => (
            <li key={recommended.category}>
              <label className="inline-check">
                <input type="checkbox" checked={selectedCategories.includes(recommended.category)}
                       disabled={recommended.questionCount === 0} onChange={() => toggleCategory(recommended.category)} />
                <strong>{recommended.displayName}</strong>
                <span className="muted small"> (우선순위 {recommended.priority} · 질문 {recommended.questionCount}개)</span>
              </label>
              <div>{recommended.reason}</div>
              {recommended.focusTopics.length > 0 && <div className="muted small">특히 볼 주제: {recommended.focusTopics.join(', ')}</div>}
            </li>
          ))}
        </ol>
        {research.recommendedCategories.length > 0 && (
          <>
            <div className="chip-row">
              {INTERVIEW_QUESTION_COUNTS.map((count) => (
                <button key={count} type="button" className={`chip ${questionCount === count ? 'chip-on' : ''}`} onClick={() => setQuestionCount(count)}>{count}문항</button>
              ))}
            </div>
            {startErrorText && <p className="error-text">{startErrorText}</p>}
            <button className="primary" onClick={startInterview} disabled={starting || selectedCategories.length === 0}>
              {starting ? '면접 준비 중…' : '선택한 분야로 모의 면접 시작'}
            </button>
            <EstimatedProgress active={starting} expectedSeconds={3} label="추천 분야에서 질문을 고르는 중" />
          </>
        )}
      </section>

      {result.experienceMatches.length > 0 && (
        <section className="card">
          <h2>내 경험 ↔ 회사 요구</h2>
          <table className="data-table">
            <thead><tr><th>회사가 원하는 것</th><th>내 경험</th><th>이렇게 말하기</th></tr></thead>
            <tbody>
              {result.experienceMatches.map((match) => (
                <tr key={match.requirement}><td>{match.requirement}</td><td>{match.myExperience}</td><td>{match.howToPresent}</td></tr>
              ))}
            </tbody>
          </table>
        </section>
      )}

      {result.expectedQuestions.length > 0 && (
        <section className="card">
          <h2>예상 질문</h2>
          {result.expectedQuestions.map((expected) => (
            <details key={expected.question} className="expected-question">
              <summary>{expected.question}</summary>
              <p className="muted small">확인하려는 것: {expected.intent}</p>
              <p>{expected.answerTip}</p>
            </details>
          ))}
        </section>
      )}

      {result.weakPointsToPrepare.length > 0 && (
        <section className="card"><h2>약점 & 대응</h2><BulletList items={result.weakPointsToPrepare} /></section>
      )}
      {result.questionsToAsk.length > 0 && (
        <section className="card"><h2>내가 물어볼 질문</h2><BulletList items={result.questionsToAsk} /></section>
      )}
      {result.interviewReviewSummary && (
        <section className="card"><h2>면접 후기·기업 리뷰</h2><p>{result.interviewReviewSummary}</p></section>
      )}
      {result.cautions.length > 0 && (
        <section className="card"><h2>주의할 점</h2><BulletList items={result.cautions} /></section>
      )}

      <section className="card">
        <h2>출처</h2>
        {research.sources.length === 0 ? <p className="muted">출처를 모으지 못했습니다.</p> : (
          <ol className="small">
            {research.sources.filter((source) => /^https?:\/\//.test(source.url)).map((source) => (
              <li key={source.url}><a href={source.url} target="_blank" rel="noopener noreferrer">{source.title}</a></li>
            ))}
          </ol>
        )}
        <p className="muted small">AI({research.modelName}) 가 {formatDateTime(research.completedAt ?? research.createdAt)}에 웹을 조사해 정리했습니다. 중요한 정보는 출처에서 한 번 더 확인하세요.</p>
      </section>
    </>
  )
}

function TitledList({ title, items }: { title: string; items: string[] }) {
  if (items.length === 0) return null
  return <><h4>{title}</h4><BulletList items={items} /></>
}

function BulletList({ items }: { items: string[] }): ReactNode {
  return <ul>{items.map((item) => <li key={item}>{item}</li>)}</ul>
}

function statusLabel(status: CompanyResearchListItem['status']) {
  return status === 'DONE' ? '완료' : status === 'PENDING' ? '조사 중' : '실패'
}

function formatDateTime(isoDateTime: string) {
  return new Date(isoDateTime).toLocaleString('ko-KR', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}
