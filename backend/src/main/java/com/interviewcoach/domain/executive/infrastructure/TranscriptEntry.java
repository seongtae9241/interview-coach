package com.interviewcoach.domain.executive.infrastructure;

/**
 * 지금까지 오간 질문과 답변 한 쌍 (답변은 가장 최근 시도). 앞뒤 답변의 모순을 찾고 꼬리 질문을 이어 가는 데 쓴다.
 *
 * @param kind MAIN / FOLLOW_UP
 */
public record TranscriptEntry(
        int sequenceNo,
        String kind,
        String question,
        String answer,
        Integer score
) {
}
