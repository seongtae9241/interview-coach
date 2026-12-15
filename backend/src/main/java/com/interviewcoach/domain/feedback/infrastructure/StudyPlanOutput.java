package com.interviewcoach.domain.feedback.infrastructure;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/** AI 학습 계획의 모양 (구조화 출력) */
public record StudyPlanOutput(
        @JsonPropertyDescription("현재 면접 준비 상태 진단 2~3문장")
        String diagnosis,
        @JsonPropertyDescription("가장 먼저 보강할 주제 3~5개. 우선순위 순")
        List<FocusTopic> focusTopics,
        @JsonPropertyDescription("답변 습관에 대한 조언 (예: 결론부터 말하기, 경험 예시 붙이기) 1~3개")
        List<String> answerHabitTips,
        @JsonPropertyDescription("앞으로 7일 학습 계획. 하루 한 줄")
        List<String> sevenDayPlan
) {
    public record FocusTopic(
            @JsonPropertyDescription("주제 이름") String topic,
            @JsonPropertyDescription("왜 약한지, 근거가 된 답변 패턴") String reason,
            @JsonPropertyDescription("무엇을 공부하고 어떻게 연습할지") String howToStudy
    ) {
    }
}
