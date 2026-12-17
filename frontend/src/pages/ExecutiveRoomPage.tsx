import { useCallback, useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, ApiError, errorMessage, UPSTREAM_INTERRUPTED } from '../api/client'
import type { ExecutiveAreaResult, ExecutiveAttempt, ExecutiveEvaluation, ExecutiveInterview, ExecutiveReport, ExecutiveTurn } from '../api/types'
import { EstimatedProgress, PageLoading } from '../components/ProgressBar'
import { formatSeconds, useSpeechRecognition, useSpeechSynthesis } from '../components/useSpeech'
import { COMPETENCY_LABELS, PRESSURE_LABELS, QUESTION_TYPE_LABELS, scoreBadgeClass, verdictBadgeClass } from './executiveLabels'

/** AI 평가는 보통 이 정도 걸린다 (예상 진행률 계산용) */
const EVALUATION_SECONDS = 30
const REPORT_SECONDS = 45
const ANSWER_MAX_LENGTH = 2000
/** 임원 면접 답변은 1분 안팎이 적당하다. 2분을 넘기면 길다고 알려 준다 */
const LONG_ANSWER_SECONDS = 120
const TTS_STORAGE_KEY = 'exec.readQuestionAloud'

type Working = 'answer' | 'next' | 'finish' | null

/** 응답만 끊기고 서버는 평가를 계속하고 있을 수 있는 실패: 연결 끊김, 앞단 프록시의 HTML 오류, "앞선 답변 평가 중" */
function mayStillBeProcessing(error: unknown) {
  return !(error instanceof ApiError) || error.code === UPSTREAM_INTERRUPTED || error.code === 'EXECUTIVE_BUSY'
}
const RECOVERY_POLL_MS = 5000
const RECOVERY_LIMIT_MS = 200_000 // 서버의 평가 잠금(3분)보다 조금 길게

/**
 * 요청을 보내고, 응답이 중간에 끊기면 같은 요청을 다시 보내지 않고 면접 상태를 다시 읽어 결과가 저장됐는지 확인한다.
 * (다시 보내면 같은 답변이 재답변으로 한 번 더 저장돼 재답변 기회를 써 버린다)
 */
async function postAndConfirm(path: string, body: unknown, interviewId: number, isDone: (fresh: ExecutiveInterview) => boolean) {
  try {
    return await api.post<ExecutiveInterview>(path, body)
  } catch (error) {
    if (!mayStillBeProcessing(error)) throw error
    const deadline = Date.now() + RECOVERY_LIMIT_MS
    while (Date.now() < deadline) {
      await new Promise((resolve) => setTimeout(resolve, RECOVERY_POLL_MS))
      try {
        const fresh = await api.get<ExecutiveInterview>(`/api/executive-interviews/${interviewId}`)
        if (isDone(fresh)) return fresh
      } catch {
        // 아직 연결이 불안정하면 계속 기다린다
      }
    }
    throw error
  }
}

/**
 * 임원 면접실.
 * 진행 중: 질문 → 답변 → (즉시 피드백 모드) 평가 카드 → 다시 답하기 / 다음 질문 / 끝내기
 * 끝난 뒤: 종합 평가 + 질문별 기록
 * 어떤 버튼을 보여 줄지는 서버가 내려 준 canAnswer / canRetry / canProceed / readyToFinish / canFinish 를 그대로 따른다.
 */
export function ExecutiveRoomPage() {
  const { interviewId } = useParams()
  const [interview, setInterview] = useState<ExecutiveInterview | null>(null)
  const [answerText, setAnswerText] = useState('')
  const [retrying, setRetrying] = useState(false)
  const [working, setWorking] = useState<Working>(null)
  const [errorText, setErrorText] = useState('')
  const bottomRef = useRef<HTMLDivElement | null>(null)
  // 음성: 말로 답한 글자가 들어갔는지(AI 에 알려 맞춤법·문장부호 감점을 막는다), 질문을 소리로 읽어 줄지
  const [spoken, setSpoken] = useState(false)
  const [readAloud, setReadAloud] = useState(() => localStorage.getItem(TTS_STORAGE_KEY) === 'on')
  const speech = useSpeechRecognition((text) => {
    setAnswerText((previous) => `${previous.trimEnd()}${previous.trim() ? ' ' : ''}${text}`.slice(0, ANSWER_MAX_LENGTH))
    setSpoken(true)
  })
  const tts = useSpeechSynthesis()

  const load = useCallback(async () => {
    try {
      setInterview(await api.get<ExecutiveInterview>(`/api/executive-interviews/${interviewId}`))
    } catch (error) {
      setErrorText(errorMessage(error))
    }
  }, [interviewId])

  useEffect(() => { load() }, [load])

  // 새 질문·평가가 오면 아래로 내려 준다
  const turnCount = interview?.turns.length ?? 0
  const attemptCount = interview?.turns.reduce((sum, turn) => sum + turn.attempts.length, 0) ?? 0
  useEffect(() => {
    if (interview?.status === 'IN_PROGRESS') bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' })
  }, [turnCount, attemptCount, interview?.status])

  // 새 질문이 나오면 (설정을 켠 경우) 소리로 읽어 준다
  const latestTurn = interview?.turns[interview.turns.length - 1]
  const latestQuestionKey = interview?.status === 'IN_PROGRESS' && interview.canAnswer ? latestTurn?.turnId : undefined
  const latestQuestionText = latestTurn?.question
  const speakQuestion = tts.speak
  useEffect(() => {
    if (readAloud && latestQuestionKey !== undefined && latestQuestionText) speakQuestion(latestQuestionText)
  }, [readAloud, latestQuestionKey, latestQuestionText, speakQuestion])

  const toggleReadAloud = () => {
    const next = !readAloud
    setReadAloud(next)
    localStorage.setItem(TTS_STORAGE_KEY, next ? 'on' : 'off')
    if (!next) tts.cancel()
  }

  if (!interview) {
    return errorText ? <p className="error-text">{errorText}</p> : <PageLoading text="면접실을 여는 중…" />
  }

  const currentTurn = interview.turns[interview.turns.length - 1]
  const immediate = interview.feedbackMode === 'IMMEDIATE'
  const showAnswerBox = interview.status === 'IN_PROGRESS' && (interview.canAnswer || retrying)

  const perform = async (kind: Working, action: () => Promise<ExecutiveInterview>) => {
    setWorking(kind)
    setErrorText('')
    try {
      const updated = await action()
      setInterview(updated)
      return updated
    } catch (error) {
      setErrorText(errorMessage(error))
      return null
    } finally {
      setWorking(null)
    }
  }

  const goNext = () => perform('next', () => api.post<ExecutiveInterview>(`/api/executive-interviews/${interview.interviewId}/next`))

  const handleAnswer = async (event: FormEvent) => {
    event.preventDefault()
    if (speech.listening) speech.abort() // 제출하면 마이크를 끈다. 아직 받아 적는 중이던 말은 버린다 (화면에 보이는 글자만 제출)
    if (!answerText.trim()) {
      setErrorText('답변을 입력해 주세요.')
      return
    }
    const attemptsBefore = currentTurn.attempts.length
    const updated = await perform('answer', () =>
      postAndConfirm(`/api/executive-interviews/${interview.interviewId}/turns/${currentTurn.turnId}/answers`,
        { answer: answerText, spoken }, interview.interviewId,
        (fresh) => (fresh.turns.find((turn) => turn.turnId === currentTurn.turnId)?.attempts.length ?? 0) > attemptsBefore))
    if (!updated) return // 실패하면 쓴 답변을 그대로 둔다
    setAnswerText('')
    setSpoken(false)
    speech.resetClock()
    setRetrying(false)
    // 실전 모드는 평가를 보여 주지 않으므로 바로 다음 질문으로 넘어간다
    if (updated.feedbackMode === 'AFTER_INTERVIEW' && updated.canProceed) {
      await goNext()
    }
  }

  const startRetry = (previousAnswer: string) => {
    setAnswerText(previousAnswer) // 이전 답변을 고쳐 쓰기 쉽게 채워 둔다
    setSpoken(false)
    speech.resetClock()
    setRetrying(true)
  }

  const finish = () => {
    if (!interview.readyToFinish && !window.confirm('면접관이 아직 평가를 마치지 않았습니다. 지금 끝내면 점수는 나오지만 합격 판정은 보류됩니다. 끝낼까요?')) return
    perform('finish', () => postAndConfirm(`/api/executive-interviews/${interview.interviewId}/finish`, undefined,
      interview.interviewId, (fresh) => fresh.status !== 'IN_PROGRESS'))
  }

  return (
    <div className="interview-room exec-room">
      <div className="room-header">
        <strong>{interview.companyName}</strong>
        {interview.positionName && <span className="muted small">{interview.positionName}</span>}
        <span className="badge badge-muted">{immediate ? '즉시 피드백' : '실전 모드'}</span>
        <span className="badge badge-muted">압박: {PRESSURE_LABELS[interview.pressureLevel]?.name}</span>
        {interview.status === 'IN_PROGRESS' && (interview.plannedMainQuestions > 0
          ? <span className="muted small">본 질문 {interview.mainQuestionsAsked}/{interview.plannedMainQuestions}</span>
          : interview.progress && (
            <span className="muted small" title="면접관이 판단 근거를 확보한 평가 영역 수. 질문 수는 정해져 있지 않습니다">
              평가 영역 {interview.progress.areasAssessed}/{interview.progress.areasTotal} 확인
            </span>
          ))}
        {tts.supported && interview.status === 'IN_PROGRESS' && (
          <label className="exec-tts-toggle small">
            <input type="checkbox" checked={readAloud} onChange={toggleReadAloud} /> 질문 소리로 듣기
          </label>
        )}
        <Link to="/executive" className="link-button">목록</Link>
      </div>

      {interview.status === 'FINISHED' && interview.report && <ReportView report={interview.report} turns={interview.turns} />}

      {interview.status === 'IN_PROGRESS' && interview.turns.length === 1 && interview.canAnswer && (
        <p className="muted small exec-intro">
          {interview.companyContextUsed ? '회사 정보를 반영해 진행합니다. ' : ''}
          실제 면접처럼 말하듯 써 주세요. 1분 안팎(300~600자)이 적당합니다.
          {speech.supported && ' 마이크 버튼을 누르면 말로 답할 수 있어요.'}
          {interview.focusCompetencies.length > 0 && ` 지난 면접에서 약했던 ${interview.focusCompetencies.map((code) => COMPETENCY_LABELS[code] ?? code).join(', ')} 쪽을 더 꼼꼼히 확인합니다.`}
        </p>
      )}

      {interview.status === 'FINISHED' && <h2 className="exec-section-title">질문별 기록</h2>}
      {interview.turns.map((turn) => (
        <TurnView key={turn.turnId} turn={turn} finished={interview.status === 'FINISHED'}
                  isCurrent={turn.turnId === currentTurn.turnId && interview.status === 'IN_PROGRESS'}
                  canRetry={interview.canRetry && !retrying && working === null}
                  maxAttempts={interview.maxAttemptsPerTurn}
                  onRetry={startRetry}
                  onSpeak={tts.supported ? () => tts.speak(turn.question) : undefined} />
      ))}

      {showAnswerBox && (
        <form onSubmit={handleAnswer} className="card exec-answer-box">
          <label htmlFor="exec-answer">{retrying ? `다시 답하기 (${currentTurn.attempts.length + 1}/${interview.maxAttemptsPerTurn}번째)` : '내 답변'}</label>
          <textarea id="exec-answer" value={answerText} onChange={(event) => setAnswerText(event.target.value)}
                    maxLength={ANSWER_MAX_LENGTH} rows={7} disabled={working !== null}
                    placeholder="결론부터 말하고, 근거가 되는 경험(본인이 한 일·결과·수치의 근거)을 이어서 말해 보세요." />
          {speech.supported && (
            <div className="exec-voice">
              <button type="button" className={speech.listening ? 'exec-mic listening' : 'exec-mic'} disabled={working !== null}
                      onClick={speech.listening ? speech.stop : speech.start} aria-pressed={speech.listening}>
                <span className="exec-mic-dot" aria-hidden="true" />
                {speech.listening ? '말하기 멈추기' : (answerText.trim() ? '이어서 말하기' : '말로 답하기')}
              </button>
              {(speech.listening || speech.elapsedSeconds > 0) && (
                <span className={speech.elapsedSeconds > LONG_ANSWER_SECONDS ? 'exec-voice-time long' : 'exec-voice-time'}>
                  말한 시간 {formatSeconds(speech.elapsedSeconds)}
                  {speech.elapsedSeconds > LONG_ANSWER_SECONDS ? ' · 2분이 넘었어요. 결론부터 짧게' : ' · 1분 안팎 권장'}
                </span>
              )}
            </div>
          )}
          {speech.listening && <p className="exec-voice-interim small" aria-live="polite">{speech.interim || '듣는 중… 말씀하세요'}</p>}
          {speech.error && <p className="error-text small" role="alert">{speech.error}</p>}
          <div className="exec-answer-meta muted small">
            <span>{answerText.length} / {ANSWER_MAX_LENGTH}자</span>
            {retrying && <button type="button" className="link-button" onClick={() => { setRetrying(false); setAnswerText('') }}>취소</button>}
          </div>
          <button type="submit" className="primary wide" disabled={working !== null}>
            {working === 'answer' ? (immediate ? '면접관이 평가하는 중…' : '답변 전달 중…') : '답변 제출'}
          </button>
          {speech.supported && (
            <p className="muted tiny exec-voice-note">
              음성은 브라우저의 음성 인식 기능으로 글자로 바뀝니다(Chrome은 Google, Safari는 Apple 서버에서 처리). 이 앱은 녹음을 받거나 저장하지 않고,
              바뀐 글자만 답변으로 보냅니다. 잘못 받아 적힌 단어는 제출 전에 고쳐 주세요.
            </p>
          )}
          <EstimatedProgress active={working === 'answer'} expectedSeconds={EVALUATION_SECONDS}
                             label={immediate ? '답변 평가' : '면접관이 답변을 듣는 중'} />
        </form>
      )}

      {interview.status === 'IN_PROGRESS' && !showAnswerBox && (
        <div className="action-row exec-actions">
          {interview.canProceed && (
            <button className="primary" onClick={goNext} disabled={working !== null}>
              {working === 'next' ? '다음 질문 준비 중…' : '다음 질문'}
            </button>
          )}
          {interview.readyToFinish && (
            <button className="primary" onClick={finish} disabled={working !== null}>
              {working === 'finish' ? '종합 평가 작성 중…' : '면접 마치고 종합 평가 받기'}
            </button>
          )}
        </div>
      )}
      {interview.status === 'IN_PROGRESS' && interview.readyToFinish && (
        <p className="muted small">면접관이 평가에 필요한 내용을 모두 확인했습니다.</p>
      )}
      {interview.status === 'IN_PROGRESS' && interview.canFinish && !interview.readyToFinish && (
        <p className="small right">
          <button className="link-button" onClick={finish} disabled={working !== null}>여기서 끝내고 종합 평가 받기</button>
        </p>
      )}
      <EstimatedProgress active={working === 'finish'} expectedSeconds={REPORT_SECONDS} label="종합 평가 작성" />

      {errorText && <p className="error-text" role="alert">{errorText}</p>}
      <div ref={bottomRef} />
    </div>
  )
}

/** 질문 하나: 면접관 말풍선 + 내 답변(들) + 평가 */
function TurnView({ turn, finished, isCurrent, canRetry, maxAttempts, onRetry, onSpeak }: {
  turn: ExecutiveTurn; finished: boolean; isCurrent: boolean; canRetry: boolean; maxAttempts: number
  onRetry: (previousAnswer: string) => void; onSpeak?: () => void
}) {
  const lastAttempt = turn.attempts[turn.attempts.length - 1]
  return (
    <section className="exec-turn">
      <div className="speech interviewer">
        <div className="speaker">
          면접관 · Q{turn.sequenceNo}
          <span className="exec-type-tag">{QUESTION_TYPE_LABELS[turn.kind === 'FOLLOW_UP' ? 'FOLLOW_UP' : turn.questionType] ?? turn.questionType}</span>
        </div>
        <p>{turn.question}</p>
        {isCurrent && onSpeak && (
          <button type="button" className="exec-listen" onClick={onSpeak} aria-label="질문 다시 듣기">▶ 다시 듣기</button>
        )}
      </div>

      {turn.attempts.map((attempt) => (
        <AttemptView key={attempt.attemptNo} attempt={attempt} showAttemptNo={turn.attempts.length > 1}
                     collapsed={!finished && attempt !== lastAttempt} />
      ))}

      {turn.intent && (finished || isCurrent) && turn.attempts.length > 0 && (
        <p className="muted small exec-intent">질문 의도: {turn.intent}</p>
      )}

      {isCurrent && canRetry && lastAttempt && (
        <div className="action-row">
          <button onClick={() => onRetry(lastAttempt.answer)}>
            다시 답하기 ({turn.attempts.length}/{maxAttempts})
          </button>
        </div>
      )}
    </section>
  )
}

function AttemptView({ attempt, showAttemptNo, collapsed }: { attempt: ExecutiveAttempt; showAttemptNo: boolean; collapsed: boolean }) {
  return (
    <>
      <div className="speech candidate">
        <div className="speaker">
          나{showAttemptNo ? ` · ${attempt.attemptNo}번째 답변` : ''}
          {attempt.score !== null && <span className={`badge ${scoreBadgeClass(attempt.score)}`}>{attempt.score}점</span>}
        </div>
        <p className="pre-wrap">{attempt.answer}</p>
      </div>
      {attempt.evaluation && (collapsed
        ? <details className="card exec-eval exec-eval-collapsed"><summary>{attempt.attemptNo}번째 답변 평가 보기</summary><EvaluationView evaluation={attempt.evaluation} /></details>
        : <div className="card exec-eval"><EvaluationView evaluation={attempt.evaluation} /></div>)}
    </>
  )
}

/** 답변 평가 카드: 총평 → 역량 점수 → 좋았던 점 / 고칠 점 / 의심 포인트 → 다시 답할 방향과 예시 */
function EvaluationView({ evaluation }: { evaluation: ExecutiveEvaluation }) {
  return (
    <>
      <div className="card-title-row">
        <h3>면접관 평가</h3>
        <span className={`badge ${scoreBadgeClass(evaluation.score)}`}>{evaluation.score}점</span>
      </div>
      <p>{evaluation.summary}</p>

      {evaluation.comparisonWithPrevious && (
        <p className="exec-compare small"><strong>이전 답변과 비교</strong> {evaluation.comparisonWithPrevious}</p>
      )}

      {evaluation.competencyScores.length > 0 && (
        <ul className="exec-competency-list">
          {evaluation.competencyScores.map((competencyScore) => (
            <li key={competencyScore.code}>
              <div className="exec-competency-head">
                <span>{competencyScore.name}</span>
                <span className="exec-dots" aria-label={`5점 중 ${competencyScore.score}점`}>
                  {[1, 2, 3, 4, 5].map((dot) => <span key={dot} className={dot <= competencyScore.score ? 'on' : ''} />)}
                </span>
              </div>
              <span className="muted small">{competencyScore.evidence}</span>
            </li>
          ))}
        </ul>
      )}

      {evaluation.verifiedPoints && evaluation.verifiedPoints.length > 0 && (
        <>
          <h4>이번 답변으로 확인된 점</h4>
          <ul className="feedback-list">
            {evaluation.verifiedPoints.map((point) => (
              <li key={point.note}><span className="badge badge-muted">{VERIFIED_OUTCOME_LABELS[point.outcome] ?? point.outcome}</span> {point.note}</li>
            ))}
          </ul>
        </>
      )}
      {evaluation.strengths.length > 0 && (
        <>
          <h4>좋았던 점</h4>
          <ul className="feedback-list feedback-good">{evaluation.strengths.map((text) => <li key={text}>{text}</li>)}</ul>
        </>
      )}
      {evaluation.rubric && evaluation.rubric.core.length > 0 && (
        <>
          <h4>이 질문에서 꼭 보여 줘야 할 것</h4>
          {evaluation.rubric.questionFocus && <p className="muted small">{evaluation.rubric.questionFocus}</p>}
          <ul className="exec-rubric">
            {evaluation.rubric.core.map((criterion) => (
              <li key={criterion.description}>
                <span className={`badge ${CRITERION_BADGES[criterion.status] ?? 'badge-muted'}`}>{CRITERION_LABELS[criterion.status] ?? criterion.status}</span>
                {' '}{criterion.description}
                {criterion.evidence && <span className="muted small"> — {criterion.evidence}</span>}
              </li>
            ))}
          </ul>
        </>
      )}
      {evaluation.improvements.length > 0 && (
        <>
          <h4>고쳐야 할 점</h4>
          <ul className="feedback-list feedback-weak">{evaluation.improvements.map((text) => <li key={text}>{text}</li>)}</ul>
        </>
      )}
      {(evaluation.optionalImprovements?.length ?? 0) > 0 && (
        <>
          <h4>있으면 더 좋은 것 <span className="muted small">(감점 아님)</span></h4>
          <ul className="feedback-list">{evaluation.optionalImprovements!.map((text) => <li key={text}>{text}</li>)}</ul>
        </>
      )}
      {(evaluation.rubric?.verifyLater.length ?? 0) > 0 && (
        <p className="muted small">이 답변만으로는 확인하지 않고 따로 물어볼 것 (감점 아님): {evaluation.rubric!.verifyLater.join(' / ')}</p>
      )}
      {evaluation.doubts.length > 0 && (
        <>
          <h4>면접관이 의심할 수 있는 부분</h4>
          <ul className="feedback-list exec-doubts">{evaluation.doubts.map((text) => <li key={text}>{text}</li>)}</ul>
        </>
      )}
      {evaluation.improvedDirection && (
        <>
          <h4>다시 답한다면</h4>
          <p>{evaluation.improvedDirection}</p>
        </>
      )}
      {evaluation.improvedAnswerExample && (
        <details className="exec-example">
          <summary>
            추천 답변 보기
            {evaluation.example?.verifiedScore != null && <span className="muted small"> · 같은 기준으로 다시 채점 {evaluation.example.verifiedScore}점</span>}
          </summary>
          <p className="improved-answer">{evaluation.improvedAnswerExample}</p>
          <p className="muted small">
            {evaluation.example?.verifiedScore != null
              ? '이 답변을 그대로 말했다고 보고 같은 기준표로 한 번 더 채점한 점수입니다. 내 실제 경험과 다른 부분은 고쳐서 말하세요.'
              : '내 실제 경험과 다른 부분은 고쳐서 말하세요. 없는 경험을 지어내지 마세요.'}
          </p>
        </details>
      )}
      {evaluation.example?.hiddenReason && <p className="muted small">{evaluation.example.hiddenReason}</p>}
      {(evaluation.example?.missingInfoQuestions.length ?? 0) > 0 && (
        <>
          <h4>더 좋은 답을 만들려면 알려 줄 것</h4>
          <ul className="feedback-list">{evaluation.example!.missingInfoQuestions.map((text) => <li key={text}>{text}</li>)}</ul>
          <p className="muted small">면접 설정의 '내 배경'에 적어 두거나 다시 답할 때 넣으면, 지어내지 않고 실제 경험으로 답변을 만듭니다.</p>
        </>
      )}
      {evaluation.questionIntent && <p className="muted small">이 질문의 의도: {evaluation.questionIntent}</p>}
      {evaluation.followUpNecessity && <p className="muted small">추가 확인 판단: {evaluation.followUpNecessity}</p>}
    </>
  )
}

const CRITERION_LABELS: Record<string, string> = { MET: '충족', PARTIAL: '부분', MISSING: '빠짐', UNVERIFIABLE: '판단 불가' }
const CRITERION_BADGES: Record<string, string> = { MET: 'badge-good', PARTIAL: 'badge-normal', MISSING: 'badge-weak' }
const VERIFIED_OUTCOME_LABELS: Record<string, string> = {
  VERIFIED: '입증됨', PARTIAL: '일부 확인', ADMITTED: '솔직히 인정', CONTRADICTED: '앞 답변과 충돌',
}
const AREA_STATUS_LABELS: Record<string, string> = {
  VERIFIED: '근거 충분', PARTIAL: '근거 일부', NOT_YET: '확인 안 됨', UNVERIFIABLE: '확인 불가',
}

/** 평가 영역별 판단 (면접이 끝날 때의 평가 지도) */
function AreaTable({ areas }: { areas: ExecutiveAreaResult[] }) {
  return (
    <ul className="exec-competency-list">
      {areas.map((area) => (
        <li key={area.code}>
          <div className="exec-competency-head">
            <span>{area.name}</span>
            <span className="small">
              <span className={`badge ${area.status === 'VERIFIED' ? 'badge-good' : area.status === 'PARTIAL' ? 'badge-normal' : 'badge-muted'}`}>
                {AREA_STATUS_LABELS[area.status] ?? area.status}
              </span>
              {area.score > 0 && (
                <span className="exec-dots" aria-label={`5점 중 ${area.score}점`}>
                  {[1, 2, 3, 4, 5].map((dot) => <span key={dot} className={dot <= area.score ? 'on' : ''} />)}
                </span>
              )}
            </span>
          </div>
          {area.basis && <span className="muted small">{area.basis}</span>}
        </li>
      ))}
    </ul>
  )
}

/** 종합 평가 12항목 + 꼬리 질문 검증 결과 */
function ReportView({ report, turns }: { report: ExecutiveReport; turns: ExecutiveTurn[] }) {
  const narrative = report.narrative
  const questionOf = (sequenceNo: number) => turns.find((turn) => turn.sequenceNo === sequenceNo)?.question ?? ''
  const evaluated = report.competencies.filter((competency) => competency.firstAttemptScore !== null)
  const areas = report.areas ?? []
  return (
    <section className="exec-report">
      <div className="stat-grid">
        <div className="stat-tile stat-highlight">
          <div className="stat-label">실전 점수 (첫 답변 기준)</div>
          <div className="stat-value">{report.firstAttemptScore}점</div>
          <span className={`badge ${verdictBadgeClass(report.firstAttemptScore, report.verdict)}`}>{report.verdict}</span>
        </div>
        <div className="stat-tile">
          <div className="stat-label">연습 후 점수 (최고 답변 기준)</div>
          <div className="stat-value">{report.bestAttemptScore}점</div>
          {report.bestAttemptScore > report.firstAttemptScore && <span className="small">다시 답하며 +{report.bestAttemptScore - report.firstAttemptScore}점</span>}
        </div>
      </div>

      {narrative ? (
        <>
          <section className="card">
            <h2>1. 총평</h2>
            <p>{narrative.overallSummary}</p>
            <h4>2. 판정 근거</h4>
            <p>{narrative.verdictReason}</p>
            {report.concluded === false && (
              <p className="muted small">면접관이 평가를 마치기 전에 끝나 합격 판정을 보류했습니다. 확인되지 않은 영역은 아래에서 볼 수 있습니다.</p>
            )}
          </section>

          {areas.length > 0 && (
            <section className="card">
              <h2>평가 영역별 판단</h2>
              {report.conclusionReason && <p className="small">{report.conclusionReason}</p>}
              <AreaTable areas={areas} />
            </section>
          )}

          <section className="card">
            <h2>3. 역량별 평가</h2>
            <CompetencyTable competencies={evaluated} comments={narrative.competencyComments} />
          </section>

          <section className="card">
            <h2>4. 강점</h2>
            <EvidenceList points={narrative.strengths} className="feedback-good" />
            <h2>5. 약점</h2>
            <EvidenceList points={narrative.weaknesses} className="feedback-weak" />
          </section>

          <section className="card">
            <h2>6. 답변 간 일관성</h2>
            <ul className="feedback-list">{narrative.consistencyFindings.map((text) => <li key={text}>{text}</li>)}</ul>
            <h2>7. 회사·직무 적합성</h2>
            <p>{narrative.companyFit}</p>
            <h2>8. 더 검증받았을 주장</h2>
            {narrative.unverifiedClaims.length > 0
              ? <ul className="feedback-list exec-doubts">{narrative.unverifiedClaims.map((text) => <li key={text}>{text}</li>)}</ul>
              : <p className="muted">없음</p>}
          </section>

          {(narrative.credibility || (narrative.topicVerifications?.length ?? 0) > 0) && (
            <section className="card">
              <h2>꼬리 질문으로 확인한 것</h2>
              {narrative.credibility && (<><h4>신뢰성·일관성</h4><p>{narrative.credibility}</p></>)}
              {narrative.topicVerifications?.map((topic) => (
                <details key={topic.mainSequenceNo} className="exec-example">
                  <summary>Q{topic.mainSequenceNo} {questionOf(topic.mainSequenceNo)}</summary>
                  <dl className="exec-verification">
                    <dt>첫 답변</dt><dd>{topic.initialAnswer}</dd>
                    <dt>더 물은 이유</dt><dd>{topic.whyProbed}</dd>
                    <dt>꼬리 질문에서 확인된 것</dt><dd>{topic.verifiedThroughFollowUps}</dd>
                    <dt>본인 기여 입증</dt><dd>{topic.contributionProof}</dd>
                    <dt>일관성</dt><dd>{topic.consistency}</dd>
                    <dt>최종 평가</dt><dd>{topic.finalAssessment}</dd>
                  </dl>
                </details>
              ))}
              {(narrative.followUpStrengths?.length ?? 0) > 0 && (
                <><h4>검증으로 드러난 강점</h4><EvidenceList points={narrative.followUpStrengths ?? []} className="feedback-good" /></>
              )}
              {(narrative.followUpWeaknesses?.length ?? 0) > 0 && (
                <><h4>검증으로 드러난 약점</h4><EvidenceList points={narrative.followUpWeaknesses ?? []} className="feedback-weak" /></>
              )}
            </section>
          )}

          <section className="card">
            <h2>9. 가장 좋았던 답변 — Q{narrative.bestAnswer.sequenceNo}</h2>
            <p className="muted small">{questionOf(narrative.bestAnswer.sequenceNo)}</p>
            <p>{narrative.bestAnswer.reason}</p>
            <h2>10. 가장 보완이 필요한 답변 — Q{narrative.needsWorkAnswer.sequenceNo}</h2>
            <p className="muted small">{questionOf(narrative.needsWorkAnswer.sequenceNo)}</p>
            <p>{narrative.needsWorkAnswer.reason}</p>
          </section>

          <section className="card ai-card">
            <h2>11. 다음 면접 전까지 고칠 것</h2>
            <ol>{narrative.priorityActions.map((text) => <li key={text}>{text}</li>)}</ol>
            <h2>12. 다음에 꼭 연습할 질문</h2>
            <ul className="follow-up-list">{narrative.nextPracticeQuestions.map((text) => <li key={text}>{text}</li>)}</ul>
            <Link to="/executive/new" className="button primary">다시 임원 면접 보기</Link>
          </section>
        </>
      ) : (
        <section className="card">
          <p className="error-text small">{report.narrativeUnavailableReason ?? '종합 평가 글을 받지 못했습니다.'}</p>
          <CompetencyTable competencies={evaluated} comments={[]} />
          {areas.length > 0 && <><h2>평가 영역별 판단</h2><AreaTable areas={areas} /></>}
        </section>
      )}
      <p className="muted small">
        점수는 AI 가 매긴 역량 점수(1~5)를 역량 가중치로 계산한 값입니다. 꼬리 질문이 이어진 주제는 첫 답만이 아니라 꼬리 질문까지 듣고 내린 결론으로 셉니다. 실제 면접 결과를 보장하지 않으며, 텍스트 답변만 평가했습니다(말투·표정 제외).
      </p>
    </section>
  )
}

function CompetencyTable({ competencies, comments }: { competencies: ExecutiveReport['competencies']; comments: { code: string; comment: string }[] }) {
  if (competencies.length === 0) return <p className="muted">평가된 역량이 없습니다.</p>
  return (
    <ul className="exec-competency-report">
      {competencies.map((competency) => (
        <li key={competency.code}>
          <div className="exec-competency-head">
            <span>{competency.name}</span>
            <span className="small">실전 <strong>{competency.firstAttemptScore}</strong>{competency.bestAttemptScore !== competency.firstAttemptScore ? ` → ${competency.bestAttemptScore}` : ''}</span>
          </div>
          <div className="progress-track exec-competency-bar" role="progressbar" aria-label={`${competency.name} ${competency.firstAttemptScore}점`}
               aria-valuemin={0} aria-valuemax={100} aria-valuenow={competency.firstAttemptScore ?? 0}>
            <div className="progress-fill" style={{ width: `${competency.firstAttemptScore ?? 0}%` }} />
          </div>
          {comments.find((comment) => comment.code === competency.code) && (
            <p className="small">{comments.find((comment) => comment.code === competency.code)?.comment}</p>
          )}
        </li>
      ))}
    </ul>
  )
}

function EvidenceList({ points, className }: { points: { point: string; sequenceNos: number[] }[]; className: string }) {
  return (
    <ul className={`feedback-list ${className}`}>
      {points.map((point) => (
        <li key={point.point}>
          {point.point}
          {point.sequenceNos.length > 0 && <span className="muted small"> (근거: {point.sequenceNos.map((no) => `Q${no}`).join(', ')})</span>}
        </li>
      ))}
    </ul>
  )
}
