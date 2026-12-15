package com.interviewcoach.domain.feedback.infrastructure;

import java.util.List;

/** 학습 계획 생성 재료: 분야별 성적과 최근에 약했던 답변들 */
public record StudyPlanInput(List<String> categoryStatLines, List<String> frequentlyMissedConcepts, List<WeakAnswer> recentWeakAnswers) {

    public record WeakAnswer(String topic, String interviewerQuestion, String candidateAnswer, Integer score) {
    }
}
