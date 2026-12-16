package com.interviewcoach.domain.executive.knowledge;

import java.util.List;
import java.util.Map;

/**
 * 임원 면접 평가 역량 하나 (executive/framework.json).
 *
 * @param code               LOGIC, EVIDENCE ... 평가 결과와 질문 데이터베이스가 이 코드로 서로를 가리킨다
 * @param weight             총점 계산 가중치 (모든 역량의 합이 100이 아니어도 된다: 평가된 역량끼리 비율로 나눈다)
 * @param anchors            점수(1~5) → 그 점수에 해당하는 답변 모습. AI 가 "느낌"이 아니라 이 기준으로 점수를 매기게 한다
 * @param verificationProbes 이 역량을 검증하는 꼬리 질문 예시
 * @param behaviorReferences 외부 행동 수준 모델(예: OPM 리더십 숙련도 L1~L5). 점수 척도가 아니라
 *                           "답변 속 행동이 혼자/팀/조직 중 어느 범위의 책임인가"를 판단하는 참고. 없으면 빈 목록
 */
public record Competency(
        String code,
        String name,
        String definition,
        int weight,
        String whyExecutivesCare,
        List<String> positiveIndicators,
        List<String> negativeIndicators,
        Map<String, String> anchors,
        List<String> verificationProbes,
        List<String> sourceIds,
        List<BehaviorReference> behaviorReferences
) {
    /** 외부 모델의 역량 하나와 그 단계별 행동 예시 */
    public record BehaviorReference(
            String framework,
            String competency,
            String definition,
            Map<String, String> levels,
            List<String> sourceIds,
            String caveat
    ) {
    }
}
