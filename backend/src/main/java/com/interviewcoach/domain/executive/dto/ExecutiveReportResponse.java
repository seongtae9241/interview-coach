package com.interviewcoach.domain.executive.dto;

import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;

import java.util.List;

/**
 * 종합 평가. 점수·판정·역량 점수는 서버가 계산했고, 나머지 글은 AI 가 썼다.
 * AI 예산이 모자라 글을 못 받은 경우 narrative 가 null 이고 점수만 있다.
 *
 * @param areas            평가 영역별 상태·점수·근거 (면접이 끝날 때의 평가 지도). 예전 면접은 빈 목록
 * @param concluded        면접관이 평가 근거가 충분하다고 판단한 뒤 끝났는지. 예전 면접은 null
 * @param conclusionReason 면접관이 끝낼 수 있다고(또는 없다고) 본 이유
 */
public record ExecutiveReportResponse(
        int firstAttemptScore,
        int bestAttemptScore,
        String verdict,
        List<CompetencyResultResponse> competencies,
        FinalReportOutput narrative,
        String narrativeUnavailableReason,
        List<AreaResultResponse> areas,
        Boolean concluded,
        String conclusionReason
) {
    /** @param status VERIFIED / PARTIAL / NOT_YET / UNVERIFIABLE, @param score 1~5 (NOT_YET 이면 0) */
    public record AreaResultResponse(String code, String name, String status, int score, String basis) {
    }

    public record CompetencyResultResponse(String code, String name, Integer firstAttemptScore, Integer bestAttemptScore, int observedCount) {
    }
}
