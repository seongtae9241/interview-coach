package com.interviewcoach.domain.question.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 객관식 보기 하나. 정답 여부(correct)는 채점할 때만 쓰고 출제 화면으로는 절대 내려 주지 않는다. */
@Getter
@Entity
@Table(name = "question_choice")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class QuestionChoice {

    /** Question 과 같은 이유로 시퀀스 + 50개 단위 미리 받기 (INSERT batch 가능) */
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "question_choice_id_generator")
    @SequenceGenerator(name = "question_choice_id_generator", sequenceName = "question_choice_seq", allocationSize = 50)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    /** 시드 파일에 적힌 순서. 화면에는 섞어서 보여 준다 */
    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    QuestionChoice(Question question, String content, boolean correct, int displayOrder) {
        this.question = question;
        this.content = content;
        this.correct = correct;
        this.displayOrder = displayOrder;
    }
}
