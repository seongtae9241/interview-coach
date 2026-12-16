package com.interviewcoach.domain.executive.infrastructure;

import java.util.List;

/**
 * 면접 하나 동안 바뀌지 않는 맥락. 프롬프트에서 캐시되는 두 번째 블록이 된다.
 * backgroundText 는 개인정보를 가린 사본이다.
 */
public record InterviewContext(
        String companyName,
        String positionName,
        String backgroundText,
        String companyContext,
        int pressureLevel,
        List<String> focusCompetencies
) {
}
