package com.interviewcoach.domain.practice.dto;

import java.util.List;

/**
 * 면접 중 화면에 보여 줄 질문. 정답·모범답안·키워드는 절대 담지 않는다 (개발자도구로 정답을 볼 수 없게).
 *
 * @param choices 객관식일 때만 채워짐. 순서는 세션 항목마다 고정된 방식으로 섞여 있다
 */
public record InterviewQuestionResponse(
        int sequence,
        String answerMode,
        Long questionId,
        String category,
        String categoryDisplayName,
        String topic,
        int difficulty,
        int importance,
        /** 이 질문이 실린 공개 면접 질문 모음 수 (중요도 배지 옆에 "n곳" 으로 보여 준다) */
        int frequencySourceCount,
        /** PUBLIC_SOURCES · AI_ESTIMATE */
        String importanceBasis,
        String interviewerQuestion,
        List<ChoiceOption> choices
) {
    public record ChoiceOption(Long choiceId, String content) {
    }
}
