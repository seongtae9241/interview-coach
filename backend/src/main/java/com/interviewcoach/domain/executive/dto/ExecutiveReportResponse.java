package com.interviewcoach.domain.executive.dto;

import com.interviewcoach.domain.executive.infrastructure.FinalReportOutput;

import java.util.List;

/**
 * 종합 평가. 점수·판정·역량 점수는 서버가 계산했고, 나머지 글은 AI 가 썼다.
 * AI 예산이 모자라 글을 못 받은 경우 narrative 가 null 이고 점수만 있다.
 */
public record ExecutiveReportResponse(
        int firstAttemptScore,
        int bestAttemptScore,
        String verdict,
        List<CompetencyResultResponse> competencies,
        FinalReportOutput narrative,
        String narrativeUnavailableReason
) {
    public record CompetencyResultResponse(String code, String name, Integer firstAttemptScore, Integer bestAttemptScore, int observedCount) {
    }
}
