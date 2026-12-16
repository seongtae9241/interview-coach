package com.interviewcoach.domain.executive.dto;

import com.interviewcoach.domain.executive.domain.FeedbackMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 임원 면접 시작 요청.
 *
 * @param companyResearchId 회사 분석 결과를 면접에 쓰려면 그 ID (선택)
 * @param background        내 경력·프로젝트·강점 요약 (선택). 개선 답변 예시는 여기와 실제 답변에 있는 사실만 쓴다
 * @param feedbackMode      IMMEDIATE(답할 때마다 평가, 다시 답하기 가능) / AFTER_INTERVIEW(실전처럼 끝나고 한꺼번에). 비우면 IMMEDIATE
 * @param pressureLevel     1 부드럽게 / 2 보통 / 3 압박. 비우면 2
 * @param mainQuestions     본 질문 수 3~8 (자기소개 포함, 꼬리 질문 제외). 비우면 5
 */
public record StartExecutiveInterviewRequest(
        @NotBlank(message = "지원 회사를 입력해 주세요.")
        @Size(max = 60, message = "회사 이름은 60자 이내로 입력해 주세요.")
        String companyName,
        @Size(max = 60, message = "지원 직무는 60자 이내로 입력해 주세요.")
        String positionName,
        @Size(max = 3000, message = "내 배경은 3,000자 이내로 입력해 주세요.")
        String background,
        Long companyResearchId,
        FeedbackMode feedbackMode,
        @Min(value = 1, message = "압박 강도는 1~3 입니다.") @Max(value = 3, message = "압박 강도는 1~3 입니다.")
        Integer pressureLevel,
        @Min(value = 3, message = "본 질문은 3~8개입니다.") @Max(value = 8, message = "본 질문은 3~8개입니다.")
        Integer mainQuestions
) {
    public FeedbackMode feedbackModeOrDefault() {
        return feedbackMode == null ? FeedbackMode.IMMEDIATE : feedbackMode;
    }

    public int pressureLevelOrDefault() {
        return pressureLevel == null ? 2 : pressureLevel;
    }

    public int mainQuestionsOrDefault() {
        return mainQuestions == null ? 5 : mainQuestions;
    }
}
