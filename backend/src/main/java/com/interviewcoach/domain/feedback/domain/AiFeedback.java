package com.interviewcoach.domain.feedback.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import com.interviewcoach.global.common.StringListJsonConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 주관식 답변 하나에 대한 AI 첨삭 결과. 답변 하나당 한 번만 만든다 (같은 답변을 여러 번 첨삭받아 비용이 새지 않게).
 */
@Getter
@Entity
@Table(name = "ai_feedback")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiFeedback extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "answer_record_id", nullable = false, unique = true)
    private Long answerRecordId;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false, columnDefinition = "text")
    private String summary;

    @Convert(converter = StringListJsonConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private List<String> strengths = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private List<String> improvements = new ArrayList<>();

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "missing_concepts", nullable = false, columnDefinition = "text")
    private List<String> missingConcepts = new ArrayList<>();

    @Column(name = "improved_answer", nullable = false, columnDefinition = "text")
    private String improvedAnswer;

    @Column(name = "follow_up_question", columnDefinition = "text")
    private String followUpQuestion;

    @Column(name = "model_name", nullable = false, length = 60)
    private String modelName;

    public static AiFeedback create(Long answerRecordId, Long memberId, int score, String summary, List<String> strengths,
                                    List<String> improvements, List<String> missingConcepts, String improvedAnswer,
                                    String followUpQuestion, String modelName) {
        AiFeedback aiFeedback = new AiFeedback();
        aiFeedback.answerRecordId = answerRecordId;
        aiFeedback.memberId = memberId;
        aiFeedback.score = Math.max(0, Math.min(100, score)); // 모델이 범위를 벗어난 값을 줘도 0~100 으로 고정
        aiFeedback.summary = summary;
        aiFeedback.strengths = new ArrayList<>(strengths == null ? List.of() : strengths);
        aiFeedback.improvements = new ArrayList<>(improvements == null ? List.of() : improvements);
        aiFeedback.missingConcepts = new ArrayList<>(missingConcepts == null ? List.of() : missingConcepts);
        aiFeedback.improvedAnswer = improvedAnswer;
        aiFeedback.followUpQuestion = followUpQuestion;
        aiFeedback.modelName = modelName;
        return aiFeedback;
    }
}
