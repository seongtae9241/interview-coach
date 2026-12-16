package com.interviewcoach.domain.executive.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 질문 하나에 대한 답변 한 번과 그 평가.
 * 다시 답하면 attemptNo 가 1, 2, 3 으로 늘어난 새 행이 생긴다 (이전 답변·평가는 비교를 위해 남겨 둔다).
 * evaluationJson 에는 AI 평가 전체와 다음 질문 제안이 들어 있다.
 */
@Getter
@Entity
@Table(name = "executive_answer")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExecutiveAnswer extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "turn_id", nullable = false)
    private Long turnId;

    @Column(name = "attempt_no", nullable = false)
    private int attemptNo;

    @Column(name = "answer_text", nullable = false, columnDefinition = "text")
    private String answerText;

    @Column(name = "score")
    private Integer score;

    @Column(name = "evaluation_json", columnDefinition = "text")
    private String evaluationJson;

    public static ExecutiveAnswer evaluated(Long turnId, int attemptNo, String answerText, int score, String evaluationJson) {
        ExecutiveAnswer answer = new ExecutiveAnswer();
        answer.turnId = turnId;
        answer.attemptNo = attemptNo;
        answer.answerText = answerText;
        answer.score = score;
        answer.evaluationJson = evaluationJson;
        return answer;
    }
}
