package com.interviewcoach.domain.executive.knowledge;

import java.util.List;

/** executive/framework.json 전체: 역량 목록 + 평가 영역 + 채점 원칙 + 피해야 할 편향 */
public record EvaluationFramework(
        String version,
        List<Competency> competencies,
        List<EvaluationArea> evaluationAreas,
        List<String> scoringPrinciples,
        List<String> biasesToAvoid
) {
}
