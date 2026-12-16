package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 임원 면접 종합 평가 12개 항목 (구조화 출력 스키마).
 * 1 총평 · 2 합격 판단 근거 · 3 역량별 코멘트 · 4 강점 · 5 약점 · 6 답변 간 일관성 · 7 회사·직무 적합성
 * · 8 검증이 부족했던 주장 · 9 가장 좋았던 답변 · 10 가장 보완이 필요한 답변 · 11 우선 개선 과제 · 12 다음 연습 질문
 */
public record FinalReportOutput(
        @JsonPropertyDescription("1. 임원 면접관의 총평 3~5문장")
        String overallSummary,
        @JsonPropertyDescription("2. 주어진 판정(verdictLabel)이 나온 이유 2~3문장. 판정을 바꾸지 말 것")
        String verdictReason,
        @JsonPropertyDescription("3. 평가된 역량마다 한두 문장 코멘트 (근거가 된 질문 번호 포함)")
        List<CompetencyComment> competencyComments,
        @JsonPropertyDescription("4. 강점 2~3개 (근거 질문 번호와 함께)")
        List<EvidencePoint> strengths,
        @JsonPropertyDescription("5. 약점 2~3개 (근거 질문 번호와 함께)")
        List<EvidencePoint> weaknesses,
        @JsonPropertyDescription("6. 답변끼리 맞지 않거나 말이 바뀐 부분. 없으면 '발견되지 않음' 한 줄")
        List<String> consistencyFindings,
        @JsonPropertyDescription("7. 지원 회사·직무와의 적합성 평가 2~4문장. 회사 정보가 부족하면 그렇다고 쓴다")
        String companyFit,
        @JsonPropertyDescription("8. 실제 면접이었다면 더 검증받았을 주장 (근거 없는 수치, 본인 역할 불분명 등)")
        List<String> unverifiedClaims,
        @JsonPropertyDescription("9. 가장 좋았던 답변")
        TurnHighlight bestAnswer,
        @JsonPropertyDescription("10. 가장 보완이 필요한 답변")
        TurnHighlight needsWorkAnswer,
        @JsonPropertyDescription("11. 다음 면접 전까지 우선 고칠 것 3개 (구체적인 행동)")
        List<String> priorityActions,
        @JsonPropertyDescription("12. 다음에 꼭 연습할 질문 3~5개 (이번 면접의 약점을 찌르는 질문)")
        List<String> nextPracticeQuestions
) {
    public record CompetencyComment(@JsonPropertyDescription("역량 코드") String code, String comment) {
    }

    public record EvidencePoint(String point, @JsonPropertyDescription("근거가 된 질문 번호들") List<Integer> sequenceNos) {
    }

    public record TurnHighlight(@JsonPropertyDescription("질문 번호") int sequenceNo, String reason) {
    }
}
