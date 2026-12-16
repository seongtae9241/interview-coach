package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/** 서버가 고른 다음 본 질문 후보. AI 는 이 중 하나를 골라 말투만 다듬을 수 있다 */
public record CandidateQuestion(
        String id,
        String type,
        String question,
        String intent,
        List<String> competencies
) {
}
