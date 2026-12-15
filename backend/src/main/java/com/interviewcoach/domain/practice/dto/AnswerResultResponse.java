package com.interviewcoach.domain.practice.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 답변 직후 보여 주는 결과. 객관식이면 정답·해설, 주관식이면 키워드 점수·놓친 개념·모범답안.
 *
 * @param nextAnswerMode 이 질문을 다음에 만나면 어떤 방식으로 묻는지 (객관식을 맞히면 SUBJECTIVE)
 */
public record AnswerResultResponse(
        Long answerRecordId,
        String answerMode,
        Boolean correct,
        Long correctChoiceId,
        String choiceExplanation,
        Integer keywordScore,
        List<String> matchedKeywords,
        List<String> missingKeywords,
        String modelAnswer,
        List<String> followUpQuestions,
        String nextAnswerMode,
        LocalDateTime nextReviewAt
) {
}
