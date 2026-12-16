package com.interviewcoach.domain.question.dto;

import java.util.List;

/** seed/questions/*.json 한 항목의 모양 (docs/question-schema.md 참고) */
public record SeedQuestion(
        String code,
        String category,
        String topic,
        int difficulty,
        /** 3 단골 · 2 자주 · 1 가끔 (없으면 2로 본다) */
        Integer importance,
        /** 중요도의 근거: PUBLIC_SOURCES · AI_ESTIMATE (없으면 AI_ESTIMATE) */
        String importanceBasis,
        /** 이 질문이 실린 공개 기술면접 질문 모음 "owner/repo" 목록 */
        List<String> frequencySources,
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
