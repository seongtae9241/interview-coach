package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 면접 세션 안의 질문 한 칸: 몇 번째로, 어떤 방식으로 묻는지, 그리고 답변 기록 id */
@Getter
@Entity
@Table(name = "interview_session_item")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterviewSessionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id")
    private InterviewSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private int sequence;

    @Enumerated(EnumType.STRING)
    @Column(name = "answer_mode", nullable = false, length = 20)
    private AnswerMode answerMode;

    /** 답했으면 AnswerRecord id, 아직이거나 패스했으면 null */
    @Column(name = "answer_record_id")
    private Long answerRecordId;

    InterviewSessionItem(InterviewSession session, Question question, int sequence, AnswerMode answerMode) {
        this.session = session;
        this.question = question;
        this.sequence = sequence;
        this.answerMode = answerMode;
    }

    public void linkAnswerRecord(Long answerRecordId) {
        this.answerRecordId = answerRecordId;
    }

    public boolean isAnswered() {
        return answerRecordId != null;
    }
}
