package com.interviewcoach.domain.executive.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 임원 면접 화면 전체 상태. 버튼을 보여 줄지 말지는 화면이 추측하지 않고 서버가 정해서 내려 준다.
 *
 * @param canAnswer     지금 질문에 아직 답하지 않음
 * @param canRetry      즉시 피드백 모드에서 같은 질문에 다시 답할 수 있음
 * @param canProceed    다음 질문으로 넘어갈 수 있음
 * @param readyToFinish 면접관이 더 물을 것이 없다고 판단함 (남은 본 질문 0개 등) → 종료 버튼 강조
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
        ExecutiveReportResponse report,
        LocalDateTime createdAt,
        LocalDateTime finishedAt
) {
}
