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
