package com.interviewcoach.domain.practice.dto;

import com.interviewcoach.domain.question.domain.QuestionCategory;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;

/**
 * 면접 시작 요청.
 *
 * @param categories    분야 목록 (비우면 전체)
 * @param questionCount 질문 수 3~100 (한 번에 길게 연습하고 싶을 때를 위해 100까지 허용)
 * @param basicOnly     true 면 기초(난이도 1) 질문만 낸다. 예전 화면과의 호환용으로, minDifficulty=maxDifficulty=1 과 같다
 * @param wrongOnly     true 면 오답 노트에 남아 있는(아직 다시 맞히지 못한) 질문만 낸다
 * @param minDifficulty 출제할 가장 쉬운 난이도 1~3 (비우면 1)
 * @param maxDifficulty 출제할 가장 어려운 난이도 1~3 (비우면 3)
 */
public record StartInterviewRequest(
        List<QuestionCategory> categories,
        @Min(value = 3, message = "질문은 3개 이상이어야 합니다.")
        @Max(value = 100, message = "질문은 100개 이하로 골라 주세요.")
        int questionCount,
        Boolean basicOnly,
        Boolean wrongOnly,
        @Min(value = 1, message = "난이도는 1~3 사이로 골라 주세요.")
        @Max(value = 3, message = "난이도는 1~3 사이로 골라 주세요.")
        Integer minDifficulty,
        @Min(value = 1, message = "난이도는 1~3 사이로 골라 주세요.")
        @Max(value = 3, message = "난이도는 1~3 사이로 골라 주세요.")
        Integer maxDifficulty
) {

    /** 실제로 적용할 난이도 범위. 기초만(basicOnly)이면 1~1 */
    public DifficultyRange difficultyRange() {
        if (isBasicOnly()) {
            return new DifficultyRange(1, 1);
        }
        return new DifficultyRange(minDifficulty == null ? 1 : minDifficulty, maxDifficulty == null ? 3 : maxDifficulty);
    }

    /** 최소 난이도가 최대 난이도보다 크면 거절 (예: 3~1) */
    @AssertTrue(message = "가장 쉬운 난이도가 가장 어려운 난이도보다 클 수 없습니다.")
    public boolean isDifficultyRangeValid() {
        DifficultyRange range = difficultyRange();
        return range.min() <= range.max();
    }

    /** 난이도 범위 (양 끝 포함) */
    public record DifficultyRange(int min, int max) {
        public boolean contains(int difficulty) {
            return min <= difficulty && difficulty <= max;
        }
    }

    /** 오답만 다시 풀지 (값이 없으면 false) */
    public boolean isWrongOnly() {
        return Boolean.TRUE.equals(wrongOnly);
    }

    /** 기초 질문만 낼지 (값이 없으면 false) */
    public boolean isBasicOnly() {
        return Boolean.TRUE.equals(basicOnly);
    }
}
