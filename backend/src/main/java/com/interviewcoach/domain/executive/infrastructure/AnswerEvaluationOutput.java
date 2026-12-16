package com.interviewcoach.domain.executive.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * 답변 하나에 대한 임원 면접관의 평가 (구조화 출력 스키마).
 * 점수는 프레임워크의 1·3·5점 기준(anchor)에 맞춰 역량별로 매기고, 근거(evidence)를 점수보다 먼저 쓰게 한다.
 */
public record AnswerEvaluationOutput(
        @JsonPropertyDescription("이 답변 전체 점수 0~100. 역량별 점수와 어긋나지 않게")
        int score,
        @JsonPropertyDescription("임원 면접관 입장의 한두 문장 총평 (존댓말)")
        String summary,
        @JsonPropertyDescription("이 질문이 보려던 역량별 평가. 근거를 먼저 쓰고 1~5점")
        List<CompetencyScore> competencyScores,
        @JsonPropertyDescription("좋았던 점 1~3개. 답변의 어느 말이 왜 좋았는지 구체적으로")
        List<String> strengths,
        @JsonPropertyDescription("고쳐야 할 점 1~4개. 무엇이 부족했고 어떻게 고치면 되는지")
        List<String> improvements,
        @JsonPropertyDescription("면접관이 의심하거나 검증하고 싶어질 지점: 근거 없는 수치, '우리'만 있고 본인 역할이 없는 부분, 앞 답변과의 모순 등. 없으면 빈 배열")
        List<String> doubts,
        @JsonPropertyDescription("다시 답할 때의 방향: 어떤 순서로 무엇을 넣어 말하면 좋은지 2~4문장")
        String improvedDirection,
        @JsonPropertyDescription("다듬은 답변 예시 (구어체 존댓말, 4~7문장). 지원자가 말한 사실과 배경 정보에 있는 사실만 쓰고, 없는 사실은 [구체적 수치], [본인이 맡은 일] 같은 빈칸으로 남긴다")
        String improvedAnswerExample,
        @JsonPropertyDescription("다시 답한 경우 이전 답변보다 나아진 점과 여전히 부족한 점. 첫 답변이면 빈 문자열")
        String comparisonWithPrevious,
        @JsonPropertyDescription("이 질문의 의도를 지원자에게 설명하는 한 문장 (평가 공개 후에 보여 준다)")
        String questionIntentExplained,
        @JsonPropertyDescription("다음 진행 제안")
        NextStep next
) {
    public record CompetencyScore(
            @JsonPropertyDescription("역량 코드. 주어진 목록의 코드만") String code,
            @JsonPropertyDescription("이 점수를 준 근거: 답변의 어떤 말 때문인지 (한 문장)") String evidence,
            @JsonPropertyDescription("1~5 정수. 기준표의 1·3·5점 설명에 맞춰서") int score
    ) {
    }

    public record NextStep(
            @JsonPropertyDescription("FOLLOW_UP(같은 주제 꼬리 질문) / NEXT_MAIN(다음 본 질문) / END(면접 종료) 중 하나") String action,
            @JsonPropertyDescription("FOLLOW_UP 이면 적용한 꼬리 질문 규칙 ID, 아니면 빈 문자열") String ruleId,
            @JsonPropertyDescription("NEXT_MAIN 이면 고른 후보 질문 ID, 아니면 빈 문자열") String questionId,
            @JsonPropertyDescription("면접관이 실제로 할 말 (구어체 존댓말 한두 문장). FOLLOW_UP 이면 방금 답변의 구체적인 말을 짚어서 묻는다. NEXT_MAIN 이면 후보 질문을 자연스럽게 다듬은 문장. END 면 빈 문자열") String question,
            @JsonPropertyDescription("이 질문으로 확인하려는 것 (지원자에게는 나중에 공개)") String intent,
            @JsonPropertyDescription("이 질문이 보는 역량 코드 1~3개") List<String> competencies
    ) {
    }
}
