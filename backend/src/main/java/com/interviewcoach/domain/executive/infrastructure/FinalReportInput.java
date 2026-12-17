package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/**
 * 종합 평가 요청. 점수는 서버가 역량 가중치로 미리 계산해서 넘긴다 (AI 가 총점을 지어내지 않도록).
 *
 * @param turns           질문마다 첫 답변·최종 답변과 각각의 점수·평가 요약
 * @param topics          주제(본 질문 + 꼬리 질문)마다 무엇을 왜 확인했고 결과가 어땠는지. 검증 장부가 없던 면접은 빈 목록
 * @param finalAssessment 끝날 때의 평가 지도 (영역별 상태·점수). 없으면 null
 * @param concluded       면접관이 평가를 마친 뒤 끝났는지. 평가 지도가 없던 면접은 null
 */
public record FinalReportInput(
        InterviewContext context,
        List<TurnSummary> turns,
        int firstAttemptScore,
        int bestAttemptScore,
        String verdictLabel,
        List<CompetencyResult> competencyResults,
        List<TopicSummary> topics,
        AnswerEvaluationOutput.InterviewAssessment finalAssessment,
        Boolean concluded
) {
    public record TurnSummary(int sequenceNo, String kind, String question, String intent, String firstAnswer, int firstScore,
                              String finalAnswer, int finalScore, int attempts, List<String> doubts) {
    }

    /**
     * @param initialScore   본 질문 첫 답변 점수 (꼬리 질문 전)
     * @param unresolved     끝내 확인되지 않은 의문 (단계/중요도, 몇 번 물었는지, 내용)
     * @param finalState     마지막 답변 뒤 상태 (SUFFICIENT 등)
     * @param finalAssessment 주제 전체를 듣고 내린 역량별 결론
     */
    public record TopicSummary(int mainSequenceNo, String question, int initialScore, int followUpsAsked,
                               List<AnswerEvaluationOutput.ResolvedIssue> resolved, List<String> unresolved, String finalState,
                               List<AnswerEvaluationOutput.TopicCompetency> finalAssessment) {
    }

    public record CompetencyResult(String code, String name, Integer firstAttemptScore, Integer bestAttemptScore, int observedCount) {
    }
}
