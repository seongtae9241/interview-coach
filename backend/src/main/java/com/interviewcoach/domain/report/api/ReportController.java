package com.interviewcoach.domain.report.api;

import com.interviewcoach.domain.report.application.DashboardService;
import com.interviewcoach.domain.report.application.StudyPlanService;
import com.interviewcoach.domain.report.application.WeaknessReportService;
import com.interviewcoach.domain.report.dto.DashboardResponse;
import com.interviewcoach.domain.report.dto.StudyPlanResponse;
import com.interviewcoach.domain.report.dto.WeaknessReportResponse;
import com.interviewcoach.global.security.LoginMember;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 리포트 API.
 * <pre>
 * GET  /api/dashboard                 첫 화면 요약
 * GET  /api/reports/weakness          약점 분석
 * GET  /api/reports/study-plan        최근 AI 학습 계획 (없으면 204)
 * POST /api/reports/study-plan        학습 계획 만들기
 * </pre>
 */
@RestController
@RequiredArgsConstructor
public class ReportController {

    private final DashboardService dashboardService;
    private final WeaknessReportService weaknessReportService;
    private final StudyPlanService studyPlanService;

    @GetMapping("/api/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal LoginMember loginMember) {
        return dashboardService.buildDashboard(loginMember.memberId());
    }

    @GetMapping("/api/reports/weakness")
    public WeaknessReportResponse weakness(@AuthenticationPrincipal LoginMember loginMember) {
        return weaknessReportService.buildReport(loginMember.memberId());
    }

    @GetMapping("/api/reports/study-plan")
    public ResponseEntity<StudyPlanResponse> latestStudyPlan(@AuthenticationPrincipal LoginMember loginMember) {
        return studyPlanService.findLatestPlan(loginMember.memberId())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/api/reports/study-plan")
    public StudyPlanResponse createStudyPlan(@AuthenticationPrincipal LoginMember loginMember) {
        return studyPlanService.createPlan(loginMember.memberId());
    }
}
