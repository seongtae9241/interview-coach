package com.interviewcoach.domain.report.dto;

import com.interviewcoach.domain.feedback.infrastructure.StudyPlanOutput;

import java.time.LocalDateTime;

/**
 * @param source "AI"(Claude 가 작성) 또는 "RULE"(AI 키가 없을 때 통계로 만든 기본 계획)
 */
public record StudyPlanResponse(StudyPlanOutput plan, String source, String modelName, LocalDateTime createdAt) {
}
