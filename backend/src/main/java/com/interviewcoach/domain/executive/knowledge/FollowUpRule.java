package com.interviewcoach.domain.executive.knowledge;

import java.util.List;

/**
 * 꼬리 질문 규칙 하나 (executive/follow_up_rules.json).
 * 답변에서 trigger 가 보이면 purpose 를 위해 examples 같은 질문을 던진다.
 * 같은 trigger 에는 누구에게나 같은 규칙을 적용해 면접을 공정하게 만든다.
 */
public record FollowUpRule(
        String id,
        String name,
        String trigger,
        String purpose,
        List<String> examples,
        List<String> competencies,
        int minPressure,
        int priority,
        List<String> sourceIds
) {
}
