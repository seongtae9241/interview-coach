package com.interviewcoach.domain.executive.dto;

import com.interviewcoach.domain.executive.infrastructure.AnswerEvaluationOutput;
import com.interviewcoach.domain.executive.knowledge.ExecutiveKnowledgeBase;

import java.util.List;

/** 답변 하나의 평가 (화면용). 다음 질문 제안(next)은 서버 내부용이라 내보내지 않는다 */
public record EvaluationResponse(
        int score,
        String summary,
        List<CompetencyScoreResponse> competencyScores,
        List<String> strengths,
        List<String> improvements,
        List<String> doubts,
        String improvedDirection,
        String improvedAnswerExample,
        String comparisonWithPrevious,
        String questionIntent,
        List<VerifiedPointResponse> verifiedPoints,
        String followUpNecessity
) {
    public record CompetencyScoreResponse(String code, String name, int score, String evidence) {
    }

    /** 이 답변으로 풀린 의문 (꼬리 질문에 답해서 확인된 것) */
    public record VerifiedPointResponse(String outcome, String note) {
    }

    public static EvaluationResponse from(AnswerEvaluationOutput output, ExecutiveKnowledgeBase knowledgeBase) {
        List<CompetencyScoreResponse> competencyScores = output.competencyScores() == null ? List.of() : output.competencyScores().stream()
                .filter(competencyScore -> knowledgeBase.isCompetency(competencyScore.code()))
                .map(competencyScore -> new CompetencyScoreResponse(competencyScore.code(),
                        knowledgeBase.competency(competencyScore.code()).map(competency -> competency.name()).orElse(competencyScore.code()),
                        competencyScore.score(), competencyScore.evidence()))
                .toList();
        return new EvaluationResponse(output.score(), output.summary(), competencyScores,
                nullToEmpty(output.strengths()), nullToEmpty(output.improvements()), nullToEmpty(output.doubts()),
                output.improvedDirection(), output.improvedAnswerExample(), output.comparisonWithPrevious(), output.questionIntentExplained(),
                output.verification() == null || output.verification().resolvedIssues() == null ? List.of()
                        : output.verification().resolvedIssues().stream()
                        .filter(issue -> issue != null && issue.note() != null && !issue.note().isBlank())
                        .map(issue -> new VerifiedPointResponse(issue.outcome(), issue.note())).toList(),
                output.verification() == null ? null : output.verification().followUpNecessity());
    }

    private static List<String> nullToEmpty(List<String> values) {
        return values == null ? List.of() : values;
    }
}
