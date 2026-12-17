package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 추천 답변 검증 (구조화 출력 스키마).
 * 방금 평가에서 만든 추천 답변을 "지원자가 이 문장을 그대로 답했다"고 보고, 같은 기준표로 실제처럼 다시 채점한다.
 * 이 점수가 낮거나 지어낸 사실이 있으면 서버가 추천 답변을 보여 주지 않는다.
 */
public record ExampleCheckOutput(
        @JsonPropertyDescription("기준표의 핵심·보조 요소별 판정 (같은 id)")
        List<AnswerEvaluationOutput.Criterion> criteria,
        @JsonPropertyDescription("감점 사유. 기준표에 있는 요소나 답변에 실제로 있는 문제만. 없으면 빈 배열")
        List<String> deductions,
        @JsonPropertyDescription("추천 답변에 있지만 지원자 답변·배경·앞선 대화 어디에도 없는 사실 (지어낸 경험·수치·성과). 없으면 빈 배열")
        List<String> unsupportedFacts,
        @JsonPropertyDescription("실제 채점처럼 매긴 점수 0~100")
        int score,
        @JsonPropertyDescription("점수 이유 한 문장")
        String reason
) {
}
