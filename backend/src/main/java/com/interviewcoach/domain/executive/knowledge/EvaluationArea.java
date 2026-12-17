package com.interviewcoach.domain.executive.knowledge;

import java.util.List;

/**
 * 면접을 끝내도 되는지 판단하는 평가 영역 (executive/framework.json 의 evaluationAreas).
 * 점수 계산은 역량(Competency)으로 하고, 영역은 "무엇을 아직 확인하지 못했는가"를 보는 지도다.
 *
 * @param competencies  이 영역의 근거가 되는 역량 코드
 * @param questionTypes 이 영역을 확인하기 좋은 본 질문 유형 (비어 있으면 따로 묻지 않고 대화 전체로 판단)
 */
public record EvaluationArea(String code, String name, String question, List<String> competencies, List<String> questionTypes) {
}
