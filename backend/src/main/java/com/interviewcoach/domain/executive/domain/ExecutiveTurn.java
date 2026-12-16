package com.interviewcoach.domain.executive.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import com.interviewcoach.global.common.StringListJsonConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
 * 면접관이 던진 질문 하나.
 *
 * <p>intent(질문 의도)는 면접이 끝나기 전에는 화면에 보여 주지 않는다. 의도를 알고 답하면 연습 효과가 줄어든다.
 * 즉시 피드백 모드에서는 평가와 함께 의도를 보여 준다.
 */
@Getter
@Entity
@Table(name = "executive_turn")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExecutiveTurn extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "interview_id", nullable = false)
    private Long interviewId;

    @Column(name = "sequence_no", nullable = false)
    private int sequenceNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    private TurnKind kind;

    /** 꼬리 질문이면 어느 본 질문에서 나왔는지 */
    @Column(name = "parent_turn_id")
    private Long parentTurnId;

    /** 질문 데이터베이스의 ID (본 질문). 꼬리 질문은 null */
    @Column(name = "question_code", length = 40)
    private String questionCode;

    @Column(name = "question_type", length = 40)
    private String questionType;

    @Column(name = "question_text", nullable = false, length = 1000)
    private String questionText;

    @Column(name = "intent", length = 1000)
    private String intent;

    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "competencies", nullable = false, columnDefinition = "text")
    private List<String> competencies = new ArrayList<>();

    /** 꼬리 질문을 만든 규칙 ID (FOLLOW_UP_QUESTION_RULES 의 VERIFY_METRIC 등) */
    @Column(name = "follow_up_rule", length = 40)
    private String followUpRule;

    public static ExecutiveTurn main(Long interviewId, int sequenceNo, String questionCode, String questionType,
                                     String questionText, String intent, List<String> competencies) {
        ExecutiveTurn turn = base(interviewId, sequenceNo, TurnKind.MAIN, questionText, intent, competencies);
        turn.questionCode = questionCode;
        turn.questionType = questionType;
        return turn;
    }

    public static ExecutiveTurn followUp(Long interviewId, int sequenceNo, Long parentTurnId, String questionText,
                                         String intent, List<String> competencies, String followUpRule) {
        ExecutiveTurn turn = base(interviewId, sequenceNo, TurnKind.FOLLOW_UP, questionText, intent, competencies);
        turn.parentTurnId = parentTurnId;
        turn.questionType = "FOLLOW_UP";
        turn.followUpRule = followUpRule;
        return turn;
    }

    private static ExecutiveTurn base(Long interviewId, int sequenceNo, TurnKind kind, String questionText, String intent,
                                      List<String> competencies) {
        ExecutiveTurn turn = new ExecutiveTurn();
        turn.interviewId = interviewId;
        turn.sequenceNo = sequenceNo;
        turn.kind = kind;
        turn.questionText = truncate(questionText, 1000);
        turn.intent = truncate(intent, 1000);
        turn.competencies = new ArrayList<>(competencies == null ? List.of() : competencies);
        return turn;
    }

    /** 이 질문이 속한 본 질문의 ID (본 질문이면 자기 자신) */
    public Long mainTurnId() {
        return kind == TurnKind.MAIN ? id : parentTurnId;
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }
}
