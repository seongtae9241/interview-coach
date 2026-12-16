import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { api, errorMessage } from '../api/client'
import type { AnswerDetail } from '../api/types'
import { AiFeedbackPanel } from '../components/AiFeedbackPanel'
import { CorrectBadge, ScoreBadge } from '../components/ScoreBadge'
import { PageLoading } from '../components/ProgressBar'

/** 답변 하나를 자세히: 내 답 vs 모범답안, 빠뜨린 키워드, AI 첨삭 */
export function AnswerDetailPage() {
  const { answerRecordId } = useParams()
  const [answerDetail, setAnswerDetail] = useState<AnswerDetail | null>(null)
  const [errorText, setErrorText] = useState('')

  useEffect(() => {
    api.get<AnswerDetail>(`/api/answers/${answerRecordId}`).then(setAnswerDetail).catch((error) => setErrorText(errorMessage(error)))
  }, [answerRecordId])

  if (errorText) return <p className="error-text">{errorText}</p>
  if (!answerDetail) return <PageLoading />

  const isMultipleChoice = answerDetail.answerMode === 'MULTIPLE_CHOICE'
  return (
    <>
      <p className="muted">{answerDetail.categoryDisplayName} · {answerDetail.topic} · {new Date(answerDetail.answeredAt).toLocaleString('ko-KR')}</p>
      <div className="speech interviewer">
        <div className="speaker">면접관</div>
        <p>{answerDetail.interviewerQuestion}</p>
      </div>
      <div className="speech candidate">
        <div className="speaker">나 {isMultipleChoice ? <CorrectBadge correct={answerDetail.correct} /> : <ScoreBadge score={answerDetail.keywordScore} label="키워드" />}</div>
        <p className="pre-wrap">{isMultipleChoice ? answerDetail.selectedChoiceContent : answerDetail.answerText}</p>
      </div>

      <section className="card">
        {isMultipleChoice && (
          <>
            <h4>정답</h4>
            <p>{answerDetail.correctChoiceContent}</p>
            <p className="muted">{answerDetail.choiceExplanation}</p>
          </>
        )}
        {!isMultipleChoice && (
          <div className="keyword-row">
            {answerDetail.matchedKeywords.map((keyword) => <span key={keyword} className="badge badge-good">✓ {keyword}</span>)}
            {answerDetail.missingKeywords.map((keyword) => <span key={keyword} className="badge badge-weak">✗ {keyword}</span>)}
          </div>
        )}
        <h4>모범 답안</h4>
        <p className="pre-wrap">{answerDetail.modelAnswer}</p>
        {answerDetail.followUpQuestions.length > 0 && (
          <>
            <h4>꼬리질문</h4>
            <ul className="follow-up-list">{answerDetail.followUpQuestions.map((followUp) => <li key={followUp}>{followUp}</li>)}</ul>
          </>
        )}
      </section>

      {!isMultipleChoice && <AiFeedbackPanel answerRecordId={answerDetail.answerRecordId} />}
    </>
  )
}
