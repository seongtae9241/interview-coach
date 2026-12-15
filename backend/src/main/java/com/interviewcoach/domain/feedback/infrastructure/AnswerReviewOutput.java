package com.interviewcoach.domain.feedback.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * AI 첨삭 결과의 모양. Claude 의 구조화 출력(structured outputs)이 이 클래스로부터 JSON 스키마를 만들어
 * 응답이 반드시 이 형태로 오게 한다 → 문자열 파싱 실패로 화면이 깨지는 일이 없다.
 */
public record AnswerReviewOutput(
        @JsonPropertyDescription("0~100 사이 정수 점수. 1~3년차 기술면접 기준으로 이 답변을 들었을 때의 평가")
        int score,
        @JsonPropertyDescription("한두 문장 총평 (면접관 말투)")
        String summary,
        @JsonPropertyDescription("잘한 점 1~3개")
        List<String> strengths,
        @JsonPropertyDescription("아쉬운 점과 고칠 방법 1~4개. 무엇을 어떻게 말하면 좋을지 구체적으로")
        List<String> improvements,
        @JsonPropertyDescription("답변에서 빠졌거나 틀린 핵심 개념 이름 (짧은 명사, 0~5개)")
        List<String> missingConcepts,
        @JsonPropertyDescription("지원자 답변을 바탕으로 다듬은 '면접장에서 말할 답변' 4~7문장. 결론→근거→경험 순서, 존댓말 구어체")
        String improvedAnswer,
        @JsonPropertyDescription("이 답변을 들은 면접관이 이어서 던질 꼬리질문 한 개")
        String followUpQuestion
) {
}
