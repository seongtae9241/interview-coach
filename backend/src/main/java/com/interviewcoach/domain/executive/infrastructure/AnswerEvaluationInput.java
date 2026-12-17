package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/**
 * 답변 평가 요청 하나.
 *
 * <p>질문 개수 같은 고정 한도는 넘기지 않는다. 대신 면접관이 "무엇이 확인됐고 무엇이 남았는지" 판단할 수 있게
 * 이 주제의 검증 장부(topic)와 면접 전체의 평가 지도(previousAssessment)를 넘긴다.
 *
 * @param previousAttempts     같은 질문에 앞서 한 답변들과 그때 점수·고칠 점 (다시 답하기일 때 비교용)
 * @param topic                이 주제(본 질문 + 꼬리 질문)의 검증 장부. 본 질문의 첫 답이면 의문 목록이 비어 있다
 * @param previousAssessment   직전 답변까지의 평가 지도. 첫 답변이면 null
 * @param earlierTopicFindings 앞 주제들에서 끝내 확인되지 않았거나 앞뒤가 안 맞았던 점 (교차 검증용)
 * @param closingQuestion      지금 질문이 마무리 질문("마지막으로 하고 싶은 말")인지
 * @param answeredTurns        지금까지 답한 질문 수 (이번 답 제외)
 * @param questionGuide        질문 DB 의 이 질문 기대 요소·좋은 신호·나쁜 신호 (기준표의 바탕). 꼬리 질문·DB 에 없는 질문이면 null
 * @param establishedRubric    같은 질문에 앞서 답했을 때 정한 기준표. 다시 답할 때 기준을 바꾸지 않도록 그대로 넘긴다. 첫 답이면 null
 * @param previousExample      직전 답변 평가의 추천 답변과 그 검증 점수, 이번 답변이 그 추천 답변을 거의 그대로 쓴 것인지. 없으면 null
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
        TopicContext topic,
        AnswerEvaluationOutput.InterviewAssessment previousAssessment,
        List<String> earlierTopicFindings,
        boolean closingQuestion,
        int answeredTurns,
        List<CandidateQuestion> candidateMainQuestions,
        boolean spokenAnswer,
        QuestionGuide questionGuide,
        AnswerEvaluationOutput.Rubric establishedRubric,
        RecommendedExample previousExample
) {
    public record QuestionGuide(List<String> expectedElements, List<String> goodSignals, List<String> redFlags) {
    }

    /**
     * @param verifiedScore  추천 당시 같은 기준표로 다시 채점한 점수 (검증하지 못했으면 null)
     * @param answerMatches  이번 답변이 이 추천 답변과 거의 같은지 (서버가 글자 유사도로 판단)
     */
    public record RecommendedExample(String text, Integer expectedScore, Integer verifiedScore, boolean answerMatches) {
    }

    public record PreviousAttempt(int attemptNo, String answerText, int score, List<String> improvements) {
    }

    /**
     * @param mainSequenceNo        이 주제의 본 질문 번호
     * @param followUpsAsked        이 주제에서 이미 한 꼬리 질문 수
     * @param currentTargetIssueId  지금 질문(꼬리 질문)이 확인하려는 의문 id. 본 질문이면 null
     * @param openIssues            직전 답변 뒤에 남은 의문과 각각 몇 번 물었는지
     * @param resolved              이 주제에서 이미 풀린 의문들
     * @param topicAssessment       직전 답변까지의 이 주제 결론
     */
    public record TopicContext(
            int mainSequenceNo,
            int followUpsAsked,
            String currentTargetIssueId,
            List<OpenIssue> openIssues,
            List<AnswerEvaluationOutput.ResolvedIssue> resolved,
            List<AnswerEvaluationOutput.TopicCompetency> topicAssessment
    ) {
    }

    public record OpenIssue(AnswerEvaluationOutput.Issue issue, int timesAsked) {
    }
}
