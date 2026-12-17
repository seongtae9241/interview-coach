// 백엔드 응답 모양을 그대로 옮긴 타입들 (백엔드의 dto 패키지와 1:1 대응)

export type AnswerMode = 'MULTIPLE_CHOICE' | 'SUBJECTIVE'

export interface Member { memberId: number; loginId: string; nickname: string }

export interface Category { category: string; displayName: string; groupName: string; questionCount: number }

export interface ChoiceOption { choiceId: number; content: string }

export interface InterviewQuestion {
  sequence: number
  answerMode: AnswerMode
  questionId: number
  category: string
  categoryDisplayName: string
  topic: string
  difficulty: number
  /** 면접 출제 빈도: 3 단골 · 2 자주 · 1 가끔 */
  importance: number
  /** 이 질문이 실린 공개 면접 질문 모음 수 */
  frequencySourceCount: number
  importanceBasis: 'PUBLIC_SOURCES' | 'AI_ESTIMATE'
  interviewerQuestion: string
  choices: ChoiceOption[]
}

export interface AnswerResult {
  answerRecordId: number
  answerMode: AnswerMode
  correct: boolean | null
  correctChoiceId: number | null
  choiceExplanation: string
  keywordScore: number | null
  matchedKeywords: string[]
  missingKeywords: string[]
  modelAnswer: string
  followUpQuestions: string[]
  nextAnswerMode: AnswerMode
  nextReviewAt: string
}

export interface InterviewSession {
  sessionId: number
  status: 'IN_PROGRESS' | 'FINISHED'
  totalQuestionCount: number
  currentSequence: number
  currentQuestion: InterviewQuestion | null
  currentResult: AnswerResult | null
}

export interface SessionSummary {
  sessionId: number
  status: string
  startedAt: string
  finishedAt: string | null
  totalQuestionCount: number
  answeredCount: number
  multipleChoiceCorrectCount: number
  multipleChoiceCount: number
  subjectiveAverageScore: number | null
  items: {
    sequence: number; questionId: number; topic: string; categoryDisplayName: string; answerMode: AnswerMode
    answerRecordId: number | null; correct: boolean | null; score: number | null; skipped: boolean
  }[]
}

export interface SessionListItem {
  sessionId: number; status: string; startedAt: string; totalQuestionCount: number; currentSequence: number; categoriesDisplay: string
}

export interface AnswerHistoryItem {
  answerRecordId: number
  questionId: number
  category: string
  categoryDisplayName: string
  topic: string
  interviewerQuestion: string
  answerMode: AnswerMode
  correct: boolean | null
  keywordScore: number | null
  aiScore: number | null
  answerPreview: string
  answeredAt: string
}

export interface AnswerDetail {
  answerRecordId: number
  questionId: number
  categoryDisplayName: string
  topic: string
  interviewerQuestion: string
  answerMode: AnswerMode
  selectedChoiceContent: string | null
  correct: boolean | null
  correctChoiceContent: string | null
  choiceExplanation: string
  answerText: string | null
  keywordScore: number | null
  matchedKeywords: string[]
  missingKeywords: string[]
  aiScore: number | null
  modelAnswer: string
  followUpQuestions: string[]
  answeredAt: string
}

export interface AiFeedback {
  answerRecordId: number
  score: number
  summary: string
  strengths: string[]
  improvements: string[]
  missingConcepts: string[]
  improvedAnswer: string
  followUpQuestion: string | null
  modelName: string
  createdAt: string
}

/** 계정별 AI 예산 (달러). period: TOTAL(계정당 한 번) / MONTHLY(매달 다시 채움) */
export interface AiBudget { budgetUsd: number; usedUsd: number; remainingUsd: number; period: 'TOTAL' | 'MONTHLY' }

export interface AiStatus { available: boolean; budget: AiBudget }

export interface Dashboard {
  nickname: string
  totalQuestionCount: number
  seenQuestionCount: number
  subjectiveUnlockedCount: number
  dueReviewCount: number
  totalAnswerCount: number
  inProgressInterviewCount: number
  aiAvailable: boolean
  aiRemainingUsd: number
}

export interface WeaknessReport {
  totalQuestionCount: number
  seenQuestionCount: number
  subjectiveUnlockedCount: number
  totalAnswerCount: number
  multipleChoiceAccuracy: number | null
  subjectiveAverageScore: number | null
  dueReviewCount: number
  categoryStats: {
    category: string; displayName: string; groupName: string; totalQuestions: number; seenQuestions: number
    multipleChoiceAttempts: number; multipleChoiceAccuracy: number | null; subjectiveAttempts: number
    subjectiveAverageScore: number | null; level: string
  }[]
  weakQuestions: { questionId: number; topic: string; categoryDisplayName: string; currentMode: AnswerMode; latestScore: number | null; attemptCount: number; nextReviewAt: string }[]
  frequentlyMissedConcepts: { concept: string; missedCount: number }[]
  regretfulAnswers: { answerRecordId: number; topic: string; categoryDisplayName: string; answerPreview: string; score: number | null; aiSummary: string | null; answeredAt: string }[]
}

export interface StudyPlan {
  plan: {
    diagnosis: string
    focusTopics: { topic: string; reason: string; howToStudy: string }[]
    answerHabitTips: string[]
    sevenDayPlan: string[]
  }
  source: 'AI' | 'RULE'
  modelName: string | null
  createdAt: string
}

export interface QuestionStudy {
  questionId: number
  code: string
  category: string
  categoryDisplayName: string
  topic: string
  difficulty: number
  importance: number
  /** PUBLIC_SOURCES: 공개 질문 모음 등장 횟수로 정함 · AI_ESTIMATE: 자료가 부족해 AI 가 추정 */
  importanceBasis: 'PUBLIC_SOURCES' | 'AI_ESTIMATE'
  /** 이 질문이 실린 공개 기술면접 질문 모음 ("owner/repo") */
  frequencySources: string[]
  interviewerQuestion: string
  modelAnswer: string
  keyConcepts: string[]
  followUpQuestions: string[]
  source: string | null
}

/** 스프링 Page 응답 (버전에 따라 page 정보가 최상위 또는 page 객체 안에 온다) */
export interface PageResponse<T> {
  content: T[]
  totalPages?: number
  number?: number
  page?: { totalPages: number; number: number }
}

export interface ApiErrorBody { code: string; message: string }

export type CompanyResearchStatus = 'PENDING' | 'DONE' | 'FAILED'

export interface CompanyResearchResult {
  companyName: string
  oneLineSummary: string
  companyFacts: { label: string; value: string }[]
  products: { name: string; description: string }[]
  recentNews: string[]
  jobDuties: string[]
  requirements: string[]
  preferred: string[]
  techStack: string[]
  hiringProcess: string[]
  interviewReviewSummary: string
  expectedQuestions: { question: string; intent: string; answerTip: string }[]
  experienceMatches: { requirement: string; myExperience: string; howToPresent: string }[]
  weakPointsToPrepare: string[]
  questionsToAsk: string[]
  cautions: string[]
}

export interface CompanyResearch {
  researchId: number
  companyName: string
  positionName: string | null
  status: CompanyResearchStatus
  failureReason: string | null
  result: CompanyResearchResult | null
  recommendedCategories: { category: string; displayName: string; priority: number; reason: string; focusTopics: string[]; questionCount: number }[]
  sources: { title: string; url: string }[]
  modelName: string | null
  createdAt: string
  completedAt: string | null
  /** 조사 중일 때만: 서버가 실제로 본 진행 상황 */
  progress: CompanyResearchProgress | null
}

/** 회사 분석 진행 상황 (검색·페이지 읽기·정리 같은 실제 사건을 기록한 것) */
export interface CompanyResearchProgress {
  step: number
  totalSteps: number
  stepLabel: string
  currentAction: string
  searchCount: number
  maxSearches: number
  pageReadCount: number
  summaryChars: number
  activities: { at: string; text: string }[]
}

export interface CompanyResearchListItem {
  researchId: number
  companyName: string
  positionName: string | null
  status: CompanyResearchStatus
  createdAt: string
}

/** 오답 노트 한 줄 (질문 하나) */
export interface WrongAnswerItem {
  questionId: number
  code: string
  category: string
  categoryDisplayName: string
  topic: string
  interviewerQuestion: string
  difficulty: number
  wrongCount: number
  lastWrongAnswerId: number
  lastWrongMode: 'MULTIPLE_CHOICE' | 'SUBJECTIVE'
  lastWrongPreview: string
  lastWrongScore: number | null
  lastWrongAt: string
  resolved: boolean
  latestAnsweredAt: string
}

export interface WrongAnswerNote {
  totalWrongQuestionCount: number
  unresolvedCount: number
  items: WrongAnswerItem[]
}

/* ───────── 임원 면접 시뮬레이션 ───────── */

export type ExecutiveFeedbackMode = 'IMMEDIATE' | 'AFTER_INTERVIEW'

export interface ExecutiveCompetencyScore { code: string; name: string; score: number; evidence: string }

/** 답변 하나의 평가 (실전 모드에서는 면접이 끝나기 전까지 null) */
export interface ExecutiveEvaluation {
  score: number
  summary: string
  competencyScores: ExecutiveCompetencyScore[]
  strengths: string[]
  improvements: string[]
  doubts: string[]
  improvedDirection: string
  improvedAnswerExample: string | null
  comparisonWithPrevious: string
  questionIntent: string
  /** 이 답변(꼬리 질문 답)으로 확인된 점. 예전 평가에는 없다 */
  verifiedPoints?: { outcome: 'VERIFIED' | 'PARTIAL' | 'ADMITTED' | 'CONTRADICTED' | string; note: string }[]
  followUpNecessity?: string | null
  /** 이 질문의 채점 기준표 (예전 평가에는 없다) */
  rubric?: ExecutiveRubric | null
  optionalImprovements?: string[]
  /** 추천 답변 검증 결과. hiddenReason 이 있으면 improvedAnswerExample 은 null */
  example?: { expectedScore: number | null; verifiedScore: number | null; missingInfoQuestions: string[]; hiddenReason: string | null } | null
}

export interface ExecutiveCriterion { description: string; status: 'MET' | 'PARTIAL' | 'MISSING' | 'UNVERIFIABLE' | string; evidence: string | null }
export interface ExecutiveRubric { questionFocus: string; core: ExecutiveCriterion[]; supporting: ExecutiveCriterion[]; verifyLater: string[] }

export interface ExecutiveAttempt { attemptNo: number; answer: string; score: number | null; evaluation: ExecutiveEvaluation | null }

export interface ExecutiveTurn {
  turnId: number
  sequenceNo: number
  kind: 'MAIN' | 'FOLLOW_UP'
  questionType: string
  question: string
  intent: string | null
  attempts: ExecutiveAttempt[]
}

export interface ExecutiveCompetencyResult { code: string; name: string; firstAttemptScore: number | null; bestAttemptScore: number | null; observedCount: number }

export interface ExecutiveEvidencePoint { point: string; sequenceNos: number[] }
export interface ExecutiveTurnHighlight { sequenceNo: number; reason: string }

/** 종합 평가 12항목 (AI 작성). 점수·판정은 서버 계산 */
export interface ExecutiveNarrative {
  overallSummary: string
  verdictReason: string
  competencyComments: { code: string; comment: string }[]
  strengths: ExecutiveEvidencePoint[]
  weaknesses: ExecutiveEvidencePoint[]
  consistencyFindings: string[]
  companyFit: string
  unverifiedClaims: string[]
  bestAnswer: ExecutiveTurnHighlight
  needsWorkAnswer: ExecutiveTurnHighlight
  priorityActions: string[]
  nextPracticeQuestions: string[]
  /** 아래는 꼬리 질문 검증이 생긴 뒤의 종합 평가에만 있다 */
  topicVerifications?: ExecutiveTopicVerification[] | null
  credibility?: string | null
  followUpStrengths?: ExecutiveEvidencePoint[] | null
  followUpWeaknesses?: ExecutiveEvidencePoint[] | null
}

export interface ExecutiveTopicVerification {
  mainSequenceNo: number
  initialAnswer: string
  whyProbed: string
  verifiedThroughFollowUps: string
  contributionProof: string
  consistency: string
  finalAssessment: string
}

export interface ExecutiveAreaResult {
  code: string
  name: string
  status: 'VERIFIED' | 'PARTIAL' | 'NOT_YET' | 'UNVERIFIABLE' | string
  score: number
  basis: string
}

export interface ExecutiveReport {
  firstAttemptScore: number
  bestAttemptScore: number
  verdict: string
  competencies: ExecutiveCompetencyResult[]
  narrative: ExecutiveNarrative | null
  narrativeUnavailableReason: string | null
  /** 평가 영역별 결과. 예전 면접은 빈 배열 */
  areas?: ExecutiveAreaResult[]
  /** 면접관이 평가를 마친 뒤 끝났는지. 예전 면접은 null */
  concluded?: boolean | null
  conclusionReason?: string | null
}

export interface ExecutiveInterview {
  interviewId: number
  companyName: string
  positionName: string | null
  feedbackMode: ExecutiveFeedbackMode
  pressureLevel: number
  plannedMainQuestions: number
  mainQuestionsAsked: number
  maxAttemptsPerTurn: number
  status: 'IN_PROGRESS' | 'FINISHED'
  focusCompetencies: string[]
  companyContextUsed: boolean
  turns: ExecutiveTurn[]
  canAnswer: boolean
  canRetry: boolean
  canProceed: boolean
  readyToFinish: boolean
  canFinish: boolean
  /** 평가 영역 중 판단 근거가 생긴 영역 수 (질문 개수 대신 진행 표시) */
  progress?: { areasAssessed: number; areasTotal: number }
  report: ExecutiveReport | null
  createdAt: string
  finishedAt: string | null
}

export interface ExecutiveInterviewListItem {
  interviewId: number
  companyName: string
  positionName: string | null
  feedbackMode: ExecutiveFeedbackMode
  pressureLevel: number
  status: 'IN_PROGRESS' | 'FINISHED'
  firstAttemptScore: number | null
  bestAttemptScore: number | null
  verdict: string | null
  createdAt: string
  finishedAt: string | null
}
