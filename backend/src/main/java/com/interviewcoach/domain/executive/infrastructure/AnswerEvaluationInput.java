package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/**
 * 답변 평가 요청 하나.
 *
 * @param previousAttempts      같은 질문에 앞서 한 답변들과 그때 점수·고칠 점 (다시 답하기일 때 비교용)
 * @param followUpsRemaining    이 본 질문에 더 붙일 수 있는 꼬리 질문 수 (0이면 FOLLOW_UP 을 제안해도 서버가 무시)
 * @param mainQuestionsRemaining 남은 본 질문 수 (0이면 END)
 */
public record AnswerEvaluationInput(
        InterviewContext context,
        List<TranscriptEntry> transcript,
        int currentSequenceNo,
        String currentKind,
        String currentQuestion,
        String currentIntent,
        List<String> currentCompetencies,
        String answerText,
        int attemptNo,
        List<PreviousAttempt> previousAttempts,
        int followUpsRemaining,
        int mainQuestionsRemaining,
        List<CandidateQuestion> candidateMainQuestions,
        boolean spokenAnswer
) {
    public record PreviousAttempt(int attemptNo, String answerText, int score, List<String> improvements) {
    }
}
