package com.interviewcoach.domain.question.dto;

import com.interviewcoach.domain.question.domain.QuestionCategory;

/** 분야 선택 화면용: 코드, 표시 이름, 묶음, 질문 수 */
public record CategoryResponse(String category, String displayName, String groupName, long questionCount) {

    public static CategoryResponse of(QuestionCategory questionCategory, long questionCount) {
        return new CategoryResponse(questionCategory.name(), questionCategory.getDisplayName(), questionCategory.getGroupName(), questionCount);
    }
}
