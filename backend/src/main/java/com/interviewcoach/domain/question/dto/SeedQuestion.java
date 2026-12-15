package com.interviewcoach.domain.question.dto;

import java.util.List;

/** seed/questions/*.json 한 항목의 모양 (docs/question-schema.md 참고) */
public record SeedQuestion(
        String code,
        String category,
        String topic,
        int difficulty,
        String interviewerQuestion,
        List<SeedChoiceItem> choices,
        String choiceExplanation,
        String modelAnswer,
        List<List<String>> keywordGroups,
        List<String> followUps,
        String source
) {
    public record SeedChoiceItem(String text, boolean correct) {
    }
}
