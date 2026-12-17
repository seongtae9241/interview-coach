package com.interviewcoach.domain.executive.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 임원 면접 화면 전체 상태. 버튼을 보여 줄지 말지는 화면이 추측하지 않고 서버가 정해서 내려 준다.
 *
 * @param canAnswer     지금 질문에 아직 답하지 않음
 * @param canRetry      즉시 피드백 모드에서 같은 질문에 다시 답할 수 있음
 * @param canProceed    다음 질문으로 넘어갈 수 있음
 * @param readyToFinish 면접관이 평가 근거가 충분하다고 판단해 마무리 질문까지 마침 → 종료 버튼 강조
 * @param canFinish     답한 질문이 하나라도 있으면 언제든 끝낼 수 있음
 */
public record ExecutiveInterviewResponse(
        Long interviewId,
        String companyName,
        String positionName,
        String feedbackMode,
        int pressureLevel,
        int plannedMainQuestions,
        int mainQuestionsAsked,
        int maxAttemptsPerTurn,
        String status,
        List<String> focusCompetencies,
        boolean companyContextUsed,
        List<ExecutiveTurnResponse> turns,
        boolean canAnswer,
        boolean canRetry,
        boolean canProceed,
        boolean readyToFinish,
        boolean canFinish,
        EvaluationProgress progress,
        ExecutiveReportResponse report,
        LocalDateTime createdAt,
        LocalDateTime finishedAt
) {
    /** 평가 영역 중 판단 근거가 생긴 영역 수 / 전체 영역 수. 면접은 질문 개수가 아니라 이것으로 진행된다 */
    public record EvaluationProgress(int areasAssessed, int areasTotal) {
    }
}
