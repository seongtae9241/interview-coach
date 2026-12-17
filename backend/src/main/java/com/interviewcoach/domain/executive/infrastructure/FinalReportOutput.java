package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 임원 면접 종합 평가 12개 항목 (구조화 출력 스키마).
 * 1 총평 · 2 합격 판단 근거 · 3 역량별 코멘트 · 4 강점 · 5 약점 · 6 답변 간 일관성 · 7 회사·직무 적합성
 * · 8 검증이 부족했던 주장 · 9 가장 좋았던 답변 · 10 가장 보완이 필요한 답변 · 11 우선 개선 과제 · 12 다음 연습 질문
 * + 꼬리 질문 검증 결과 (주제별 첫 답변 vs 검증 후, 신뢰성, 꼬리 질문에서 확인된 강점·약점). 예전 종합 평가에는 이 항목들이 없다(null).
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
        List<String> nextPracticeQuestions,
        @JsonPropertyDescription("13. 주제별 검증 결과: 꼬리 질문이 있었던 주제만 (topics 기록 기준). 꼬리 질문이 없었으면 빈 배열")
        List<TopicVerification> topicVerifications,
        @JsonPropertyDescription("14. 경험·성과 답변의 신뢰성과 답변 간 일관성 평가 2~3문장. 꼬리 질문에서 입증된 것, 끝내 확인되지 않은 것, 솔직히 인정한 것을 구분해서")
        String credibility,
        @JsonPropertyDescription("15. 꼬리 질문을 통해 확인된 강점 (첫 답변만으로는 안 보였지만 검증 과정에서 드러난 것). 없으면 빈 배열")
        List<EvidencePoint> followUpStrengths,
        @JsonPropertyDescription("16. 꼬리 질문을 통해 드러난 약점 (그럴듯했지만 입증하지 못한 것, 책임 회피, 모순 등). 없으면 빈 배열")
        List<EvidencePoint> followUpWeaknesses
) {
    public record CompetencyComment(@JsonPropertyDescription("역량 코드") String code, String comment) {
    }

    public record EvidencePoint(String point, @JsonPropertyDescription("근거가 된 질문 번호들") List<Integer> sequenceNos) {
    }

    public record TopicVerification(
            @JsonPropertyDescription("주제의 본 질문 번호") int mainSequenceNo,
            @JsonPropertyDescription("최초 답변의 완성도: 무엇이 있었고 무엇이 빠졌는지 한 문장") String initialAnswer,
            @JsonPropertyDescription("왜 꼬리 질문이 필요했는지 한 문장") String whyProbed,
            @JsonPropertyDescription("꼬리 질문으로 실제 확인된 역량·사실 한 문장. 확인된 게 없으면 그렇다고") String verifiedThroughFollowUps,
            @JsonPropertyDescription("본인 기여도 입증 정도 한 문장") String contributionProof,
            @JsonPropertyDescription("앞뒤 답변의 일관성 한 문장") String consistency,
            @JsonPropertyDescription("최종 평가: 첫 답변 대비 올라갔는지/내려갔는지와 그 이유 한 문장") String finalAssessment
    ) {
    }

    public record TurnHighlight(@JsonPropertyDescription("질문 번호") int sequenceNo, String reason) {
    }
}
