import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { AnswerResult, InterviewSession } from '../api/types'
import { AiFeedbackPanel } from '../components/AiFeedbackPanel'
import { ScoreBadge } from '../components/ScoreBadge'
import { DifficultyBadge, ImportanceBadge } from '../components/QuestionMeta'

/**
 * 면접실: 면접관이 질문 → 지원자가 답변 → 결과(해설·모범답안·꼬리질문) → 다음 질문.
 * 객관식이면 보기를 고르고, 주관식이면 실제 면접처럼 말하듯 적는다.
 */
export function InterviewRoomPage() {
  const { sessionId } = useParams()
  const navigate = useNavigate()
  const [session, setSession] = useState<InterviewSession | null>(null)
  const [answerResult, setAnswerResult] = useState<AnswerResult | null>(null)
  const [selectedChoiceId, setSelectedChoiceId] = useState<number | null>(null)
  const [answerText, setAnswerText] = useState('')
  const [busy, setBusy] = useState(false)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<InterviewSession>(`/api/interviews/${sessionId}`)
      .then((loadedSession) => {
        if (loadedSession.status === 'FINISHED') {
          navigate(`/interview/${sessionId}/summary`, { replace: true })
          return
        }
        applySession(loadedSession)
      })
      .catch((error) => setErrorText(errorMessage(error)))
  }, [sessionId, navigate])

  const applySession = (nextSession: InterviewSession) => {
    setSession(nextSession)
    setAnswerResult(nextSession.currentResult) // 이미 답한 질문으로 돌아온 경우 결과를 그대로 보여 준다
    setSelectedChoiceId(null)
    setAnswerText('')
  }

  if (errorText && !session) return <p className="error-text">{errorText}</p>
  if (!session || !session.currentQuestion) return <p className="muted">면접관이 질문을 준비하고 있습니다…</p>

  const currentQuestion = session.currentQuestion
  const isMultipleChoice = currentQuestion.answerMode === 'MULTIPLE_CHOICE'
  const isLastQuestion = session.currentSequence >= session.totalQuestionCount

  const submitAnswer = async () => {
    setBusy(true)
    setErrorText('')
    try {
      const result = isMultipleChoice
        ? await api.post<AnswerResult>(`/api/interviews/${sessionId}/items/${currentQuestion.sequence}/choice`, { choiceId: selectedChoiceId })
        : await api.post<AnswerResult>(`/api/interviews/${sessionId}/items/${currentQuestion.sequence}/answer`, { answerText })
      setAnswerResult(result)
    } catch (error) {
      setErrorText(errorMessage(error))
    } finally {
      setBusy(false)
    }
  }

  const goNext = async () => {
    setBusy(true)
    setErrorText('')
    try {
      const nextSession = await api.post<InterviewSession>(`/api/interviews/${sessionId}/next?fromSequence=${session.currentSequence}`)
      if (nextSession.status === 'FINISHED') {
        navigate(`/interview/${sessionId}/summary`)
        return
      }
      applySession(nextSession)
      window.scrollTo({ top: 0, behavior: 'smooth' })
    } catch (error) {
      setErrorText(errorMessage(error))
    } finally {
      setBusy(false)
    }
  }

  const finishNow = async () => {
    await api.post(`/api/interviews/${sessionId}/finish`)
    navigate(`/interview/${sessionId}/summary`)
  }

  return (
    <div className="interview-room">
      <div className="room-header">
        <span className="muted">질문 {session.currentSequence} / {session.totalQuestionCount}</span>
        <span className="badge badge-muted">{currentQuestion.categoryDisplayName} · {currentQuestion.topic}</span>
        <DifficultyBadge difficulty={currentQuestion.difficulty} />
        <ImportanceBadge importance={currentQuestion.importance} sourceCount={currentQuestion.frequencySourceCount}
                         estimated={currentQuestion.importanceBasis === 'AI_ESTIMATE'} />
        <span className={`badge ${isMultipleChoice ? 'badge-normal' : 'badge-good'}`}>{isMultipleChoice ? '객관식' : '주관식'}</span>
        <button className="link-button" onClick={finishNow}>면접 끝내기</button>
      </div>

      <div className="speech interviewer">
        <div className="speaker">면접관</div>
        <p>{currentQuestion.interviewerQuestion}</p>
      </div>

      {!answerResult && isMultipleChoice && (
        <div className="choice-list">
          {currentQuestion.choices.map((choice, choiceIndex) => (
            <button key={choice.choiceId} type="button"
                    className={`choice ${selectedChoiceId === choice.choiceId ? 'choice-selected' : ''}`}
                    onClick={() => setSelectedChoiceId(choice.choiceId)}>
              <span className="choice-number">{choiceIndex + 1}</span>{choice.content}
            </button>
          ))}
        </div>
      )}

      {!answerResult && !isMultipleChoice && (
        <div className="speech candidate">
          <div className="speaker">나</div>
          <textarea value={answerText} onChange={(event) => setAnswerText(event.target.value)} rows={8} maxLength={3000}
                    placeholder="실제 면접처럼 말하듯 적어 보세요. 결론 → 이유 → 경험/예시 순서면 좋아요." />
          <div className="muted small right">{answerText.length} / 3000</div>
        </div>
      )}

      {!answerResult && (
        <div className="action-row">
          <button className="primary" onClick={submitAnswer}
                  disabled={busy || (isMultipleChoice ? selectedChoiceId === null : answerText.trim().length === 0)}>
            {busy ? '채점 중…' : '답변 제출'}
          </button>
          <button onClick={goNext} disabled={busy}>잘 모르겠어요, 넘어가기</button>
        </div>
      )}

      {answerResult && (
        <AnswerResultView result={answerResult} choices={currentQuestion.choices} selectedChoiceId={selectedChoiceId} submittedText={answerText} />
      )}

      {errorText && <p className="error-text">{errorText}</p>}

      {answerResult && (
        <div className="action-row sticky-actions">
          <button className="primary" onClick={goNext} disabled={busy}>{isLastQuestion ? '면접 마치고 결과 보기' : '다음 질문'}</button>
          <Link className="button" to="/history">답변 기록</Link>
        </div>
      )}
    </div>
  )
}

/** 답변 직후 보여 주는 결과: 정답 여부/키워드 점수, 해설, 모범답안, 꼬리질문, (주관식) AI 첨삭 */
function AnswerResultView({ result, choices, selectedChoiceId, submittedText }: {
  result: AnswerResult
  choices: { choiceId: number; content: string }[]
  selectedChoiceId: number | null
  submittedText: string
}) {
  const isMultipleChoice = result.answerMode === 'MULTIPLE_CHOICE'
  return (
    <>
      {isMultipleChoice ? (
        <div className="choice-list">
          {choices.map((choice, choiceIndex) => {
            const isCorrectChoice = choice.choiceId === result.correctChoiceId
            const isMyWrongChoice = choice.choiceId === selectedChoiceId && !isCorrectChoice
            return (
              <div key={choice.choiceId} className={`choice ${isCorrectChoice ? 'choice-correct' : ''} ${isMyWrongChoice ? 'choice-wrong' : ''}`}>
                <span className="choice-number">{choiceIndex + 1}</span>{choice.content}
              </div>
            )
          })}
        </div>
      ) : (
        submittedText && (
          <div className="speech candidate">
            <div className="speaker">나</div>
            <p className="pre-wrap">{submittedText}</p>
          </div>
        )
      )}

      <section className="card result-card">
        <div className="card-title-row">
          <h3>{isMultipleChoice ? (result.correct ? '정답입니다 🎉' : '아쉬워요, 오답입니다') : '키워드 채점 결과'}</h3>
          {!isMultipleChoice && <ScoreBadge score={result.keywordScore} />}
        </div>
        {isMultipleChoice && result.correct && <p className="muted">다음에 이 질문은 <strong>주관식</strong>으로 나옵니다. 말로 설명할 수 있는지 확인해 볼게요.</p>}
        {isMultipleChoice && <p>{result.choiceExplanation}</p>}
        {!isMultipleChoice && (
          <div className="keyword-row">
            {result.matchedKeywords.map((keyword) => <span key={keyword} className="badge badge-good">✓ {keyword}</span>)}
            {result.missingKeywords.map((keyword) => <span key={keyword} className="badge badge-weak">✗ {keyword}</span>)}
          </div>
        )}
        <h4>모범 답안</h4>
        <p className="pre-wrap">{result.modelAnswer}</p>
        {result.followUpQuestions.length > 0 && (
          <>
            <h4>면접관이 이어서 물어볼 꼬리질문</h4>
            <ul className="follow-up-list">{result.followUpQuestions.map((followUp) => <li key={followUp}>{followUp}</li>)}</ul>
          </>
        )}
        <p className="muted small">다음 복습: {new Date(result.nextReviewAt).toLocaleString('ko-KR')}</p>
      </section>

      {!isMultipleChoice && <AiFeedbackPanel answerRecordId={result.answerRecordId} />}
    </>
  )
}
