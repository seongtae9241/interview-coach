package com.interviewcoach.domain.question.dto;

import com.interviewcoach.domain.question.domain.Question;

import java.util.List;

/**
 * "질문 은행" 화면에서 공부용으로 보여 주는 질문 전체 내용 (모범답안·키워드·꼬리질문 포함).
 * 면접 진행 중에는 이 응답이 아닌 InterviewQuestionResponse(정답 정보 없음)를 쓴다.
 */
public record QuestionStudyResponse(
        Long questionId,
        String code,
        String category,
        String categoryDisplayName,
        String topic,
        int difficulty,
        int importance,
        String importanceBasis,
        List<String> frequencySources,
        String interviewerQuestion,
        String modelAnswer,
        List<String> keyConcepts,
        List<String> followUpQuestions,
        String source
) {
    public static QuestionStudyResponse from(Question question) {
        // 키워드 그룹마다 대표 표기(첫 번째 단어)만 보여 준다
        List<String> representativeKeywords = question.getKeywordGroups().stream()
                .filter(keywordGroup -> !keywordGroup.isEmpty())
                .map(keywordGroup -> keywordGroup.get(0))
                .toList();
        return new QuestionStudyResponse(question.getId(), question.getCode(), question.getCategory().name(),
                question.getCategory().getDisplayName(), question.getTopic(), question.getDifficulty(),
                question.getImportance(), question.getImportanceBasis(), question.getFrequencySources(), question.getInterviewerQuestion(), question.getModelAnswer(), representativeKeywords,
                question.getFollowUpQuestions(), question.getSource());
    }
}
