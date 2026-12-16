package com.interviewcoach.domain.practice.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 오답 노트.
 *
 * @param totalWrongQuestionCount 한 번이라도 틀린 질문 수
 * @param unresolvedCount         그중 아직 다시 맞히지 못한 질문 수
 * @param items                   보여 줄 오답 (최근에 틀린 순)
 */
public record WrongAnswerNoteResponse(
        int totalWrongQuestionCount,
        int unresolvedCount,
        List<WrongAnswerItem> items
) {

    /**
     * 오답 노트 한 줄 (질문 하나).
     *
     * @param lastWrongAnswerId 가장 최근에 틀린 답변 기록 id — 상세 화면에서 정답·해설·모범답안을 본다
     * @param lastWrongPreview  그때 고른 보기 또는 쓴 답변 앞부분
     * @param lastWrongScore    주관식이면 그때 점수 (객관식은 null)
     * @param resolved          가장 최근 답변이 오답이 아니면 true (다시 맞힘)
     */
    public record WrongAnswerItem(
            Long questionId,
            String code,
            String category,
            String categoryDisplayName,
            String topic,
            String interviewerQuestion,
            int difficulty,
            int wrongCount,
            Long lastWrongAnswerId,
            String lastWrongMode,
            String lastWrongPreview,
            Integer lastWrongScore,
            LocalDateTime lastWrongAt,
            boolean resolved,
            LocalDateTime latestAnsweredAt
    ) {
    }
}
