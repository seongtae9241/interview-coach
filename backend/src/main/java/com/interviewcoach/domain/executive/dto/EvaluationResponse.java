package com.interviewcoach.domain.executive.dto;

import com.interviewcoach.domain.executive.application.ExampleVerification;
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
        String followUpNecessity,
        RubricResponse rubric,
        List<String> optionalImprovements,
        ExampleResponse example
) {
    /** 이 질문의 채점 기준표: 핵심 요소(감점 기준)와 보조 요소, 꼬리 질문으로 확인할 것 */
    public record RubricResponse(String questionFocus, List<CriterionResponse> core, List<CriterionResponse> supporting, List<String> verifyLater) {
    }

    public record CriterionResponse(String description, String status, String evidence) {
    }

    /**
     * 추천 답변 검증 결과.
     * @param verifiedScore 같은 기준표로 다시 채점한 점수 (검증 못 했으면 null)
     * @param hiddenReason  추천 답변을 보여 주지 않는 이유 (보여 주면 null)
     */
    public record ExampleResponse(Integer expectedScore, Integer verifiedScore, List<String> missingInfoQuestions, String hiddenReason) {
    }

    public record CompetencyScoreResponse(String code, String name, int score, String evidence) {
    }

    /** 이 답변으로 풀린 의문 (꼬리 질문에 답해서 확인된 것) */
    public record VerifiedPointResponse(String outcome, String note) {
    }

    public static EvaluationResponse from(AnswerEvaluationOutput output, ExampleVerification verification, ExecutiveKnowledgeBase knowledgeBase) {
        boolean exampleShown = verification == null || verification.shown();
        List<CompetencyScoreResponse> competencyScores = output.competencyScores() == null ? List.of() : output.competencyScores().stream()
                .filter(competencyScore -> knowledgeBase.isCompetency(competencyScore.code()))
                .map(competencyScore -> new CompetencyScoreResponse(competencyScore.code(),
                        knowledgeBase.competency(competencyScore.code()).map(competency -> competency.name()).orElse(competencyScore.code()),
                        competencyScore.score(), competencyScore.evidence()))
                .toList();
        return new EvaluationResponse(output.score(), output.summary(), competencyScores,
                nullToEmpty(output.strengths()), nullToEmpty(output.improvements()), nullToEmpty(output.doubts()),
                output.improvedDirection(), exampleShown ? blankToNull(output.improvedAnswerExample()) : null,
                output.comparisonWithPrevious(), output.questionIntentExplained(),
                output.verification() == null || output.verification().resolvedIssues() == null ? List.of()
                        : output.verification().resolvedIssues().stream()
                        .filter(issue -> issue != null && issue.note() != null && !issue.note().isBlank())
                        .map(issue -> new VerifiedPointResponse(issue.outcome(), issue.note())).toList(),
                output.verification() == null ? null : output.verification().followUpNecessity(),
                output.rubric() == null ? null : new RubricResponse(output.rubric().questionFocus(), criteria(output.rubric().core()),
                        criteria(output.rubric().supporting()), nullToEmpty(output.rubric().verifyLater())),
                nullToEmpty(output.optionalImprovements()),
                example(output, verification));
    }

    private static ExampleResponse example(AnswerEvaluationOutput output, ExampleVerification verification) {
        if (output.exampleCheck() == null && verification == null) {
            return null; // 예전 평가
        }
        return new ExampleResponse(output.exampleCheck() == null ? null : output.exampleCheck().expectedScore(),
                verification == null ? null : verification.score(),
                output.exampleCheck() == null ? List.of() : nullToEmpty(output.exampleCheck().missingInfoQuestions()),
                verification == null ? null : verification.hiddenReason());
    }

    private static List<CriterionResponse> criteria(List<AnswerEvaluationOutput.Criterion> criteria) {
        return criteria == null ? List.of() : criteria.stream()
                .map(criterion -> new CriterionResponse(criterion.description(), criterion.status(), criterion.evidence())).toList();
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text;
    }

    private static List<String> nullToEmpty(List<String> values) {
        return values == null ? List.of() : values;
    }
}
