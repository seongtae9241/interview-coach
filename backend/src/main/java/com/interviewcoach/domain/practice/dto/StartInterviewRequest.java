package com.interviewcoach.domain.practice.dto;

import com.interviewcoach.domain.question.domain.QuestionCategory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;

/**
 * 면접 시작 요청.
 *
 * @param categories    분야 목록 (비우면 전체)
 * @param questionCount 질문 수 3~100 (한 번에 길게 연습하고 싶을 때를 위해 100까지 허용)
 * @param basicOnly     true 면 기초(난이도 1) 질문만 낸다. 면접 직전 기초 점검용 (비우면 전체 난이도)
 * @param wrongOnly     true 면 오답 노트에 남아 있는(아직 다시 맞히지 못한) 질문만 낸다
 */
public record StartInterviewRequest(
        List<QuestionCategory> categories,
        @Min(value = 3, message = "질문은 3개 이상이어야 합니다.")
        @Max(value = 100, message = "질문은 100개 이하로 골라 주세요.")
        int questionCount,
        Boolean basicOnly,
        Boolean wrongOnly
) {

    /** 오답만 다시 풀지 (값이 없으면 false) */
    public boolean isWrongOnly() {
        return Boolean.TRUE.equals(wrongOnly);
    }

    /** 기초 질문만 낼지 (값이 없으면 false) */
    public boolean isBasicOnly() {
        return Boolean.TRUE.equals(basicOnly);
    }
}
