package com.interviewcoach.domain.practice;

import com.interviewcoach.domain.practice.domain.AnswerMode;
import com.interviewcoach.domain.practice.domain.InterviewSession;
import com.interviewcoach.domain.practice.domain.InterviewSession.PlannedQuestion;
import com.interviewcoach.domain.practice.domain.SessionStatus;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InterviewSessionTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 9, 0);

    /** 질문 내용은 순서 진행과 무관하므로 null 질문 3개로 세션을 연다 */
    private InterviewSession openSessionWithThreeQuestions() {
        List<PlannedQuestion> plannedQuestions = List.of(
                new PlannedQuestion(null, AnswerMode.MULTIPLE_CHOICE),
                new PlannedQuestion(null, AnswerMode.MULTIPLE_CHOICE),
                new PlannedQuestion(null, AnswerMode.MULTIPLE_CHOICE));
        return InterviewSession.open(1L, List.of(QuestionCategory.JAVA), plannedQuestions, NOW);
    }

    @Test
    @DisplayName("'다음' 요청이 두 번 와도(더블 탭·재시도) 질문을 하나만 넘긴다")
    void duplicatedNextRequestDoesNotSkipQuestion() {
        InterviewSession session = openSessionWithThreeQuestions();

        session.moveToNextQuestion(1, NOW);
        session.moveToNextQuestion(1, NOW);

        assertThat(session.getCurrentSequence()).isEqualTo(2);
    }

    @Test
    @DisplayName("마지막 질문에서 '다음' 이 중복돼도 끝난 면접에서 오류가 나지 않는다")
    void duplicatedNextOnLastQuestionFinishesOnce() {
        InterviewSession session = openSessionWithThreeQuestions();
        session.moveToNextQuestion(1, NOW);
        session.moveToNextQuestion(2, NOW);

        session.moveToNextQuestion(3, NOW);
        session.moveToNextQuestion(3, NOW);

        assertThat(session.getStatus()).isEqualTo(SessionStatus.FINISHED);
    }

    @Test
    @DisplayName("번호 없이 요청하면(예전 화면) 기존처럼 바로 다음으로 넘어간다")
    void nextWithoutSequenceAlwaysMoves() {
        InterviewSession session = openSessionWithThreeQuestions();

        session.moveToNextQuestion(null, NOW);
        session.moveToNextQuestion(null, NOW);

        assertThat(session.getCurrentSequence()).isEqualTo(3);
    }
}
