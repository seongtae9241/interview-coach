package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/**
 * 종합 평가 요청. 점수는 서버가 역량 가중치로 미리 계산해서 넘긴다 (AI 가 총점을 지어내지 않도록).
 *
 * @param turns 질문마다 첫 답변·최종 답변과 각각의 점수·평가 요약
 */
public record FinalReportInput(
        InterviewContext context,
        List<TurnSummary> turns,
        int firstAttemptScore,
        int bestAttemptScore,
        String verdictLabel,
        List<CompetencyResult> competencyResults
) {
    public record TurnSummary(int sequenceNo, String kind, String question, String intent, String firstAnswer, int firstScore,
                              String finalAnswer, int finalScore, int attempts, List<String> doubts) {
    }

    public record CompetencyResult(String code, String name, Integer firstAttemptScore, Integer bestAttemptScore, int observedCount) {
    }
}
