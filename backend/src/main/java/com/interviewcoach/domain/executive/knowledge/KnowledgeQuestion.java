package com.interviewcoach.domain.executive.knowledge;

import java.util.List;

/**
 * 질문 데이터베이스의 질문 하나 (executive/questions.json).
 *
 * @param type          SELF_INTRO, MOTIVATION ... 한 면접에서 같은 유형은 한 번만 낸다
 * @param pressure      1 일반 / 2 다소 날카로움 / 3 압박. 면접 설정의 압박 강도보다 높은 질문은 내지 않는다
 * @param evidenceLevel OBSERVED: 실제로 나왔다고 보고된 질문 / EXPECTED: 자료가 권하거나 예상한 질문
 * @param companies     특정 회사에서 보고된 질문이면 그 회사 이름들 (비어 있으면 공통)
 */
public record KnowledgeQuestion(
        String id,
        String type,
        String question,
        String intent,
        List<String> competencies,
        List<String> expectedElements,
        List<String> goodSignals,
        List<String> redFlags,
        List<String> followUps,
        int pressure,
        String evidenceLevel,
        List<String> companies,
        List<String> sourceIds,
        String reliability
) {
}
