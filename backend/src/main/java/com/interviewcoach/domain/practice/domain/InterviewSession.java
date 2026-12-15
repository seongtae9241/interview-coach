package com.interviewcoach.domain.practice.domain;

import com.interviewcoach.domain.question.domain.Question;
import com.interviewcoach.domain.question.domain.QuestionCategory;
import com.interviewcoach.global.error.BusinessException;
import com.interviewcoach.global.error.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 모의 면접 한 판. 시작할 때 출제할 질문과 각 질문의 답변 방식(객관식/주관식)을 정해 순서대로 묻는다.
 * 진행 순서(currentSequence)는 세션이 직접 관리한다 → 이미 지나간 질문에 다시 답하는 것을 막는다.
 */
@Getter
@Entity
@Table(name = "interview_session")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InterviewSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    /** 선택한 분야 (쉼표로 이은 enum 이름, 예: "JAVA,SPRING") */
    @Column(name = "selected_categories", nullable = false, length = 300)
    private String selectedCategories;

    /** 지금 묻고 있는 질문 순번 (1부터) */
    @Column(name = "current_sequence", nullable = false)
    private int currentSequence;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequence ASC")
    private List<InterviewSessionItem> items = new ArrayList<>();

    public static InterviewSession open(Long memberId, List<QuestionCategory> categories, List<PlannedQuestion> plannedQuestions, LocalDateTime now) {
        InterviewSession session = new InterviewSession();
        session.memberId = memberId;
        session.status = SessionStatus.IN_PROGRESS;
        session.selectedCategories = categories.stream().map(Enum::name).collect(Collectors.joining(","));
        session.currentSequence = 1;
        session.startedAt = now;
        for (int index = 0; index < plannedQuestions.size(); index++) {
            PlannedQuestion plannedQuestion = plannedQuestions.get(index);
            session.items.add(new InterviewSessionItem(session, plannedQuestion.question(), index + 1, plannedQuestion.answerMode()));
        }
        return session;
    }

    public InterviewSessionItem getCurrentItem() {
        return findItem(currentSequence);
    }

    public InterviewSessionItem findItem(int sequence) {
        return items.stream().filter(item -> item.getSequence() == sequence).findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_ITEM_NOT_CURRENT));
    }

    /** 지금 차례인 질문에만 답할 수 있다 */
    public InterviewSessionItem requireAnswerableItem(int sequence) {
        if (status == SessionStatus.FINISHED) {
            throw new BusinessException(ErrorCode.SESSION_ALREADY_FINISHED);
        }
        if (sequence != currentSequence) {
            throw new BusinessException(ErrorCode.SESSION_ITEM_NOT_CURRENT);
        }
        InterviewSessionItem currentItem = getCurrentItem();
        if (currentItem.isAnswered()) {
            throw new BusinessException(ErrorCode.ALREADY_ANSWERED);
        }
        return currentItem;
    }

    /**
     * 다음 질문으로 넘어간다. 마지막 질문 다음이면 면접을 끝낸다. (답하지 않고 넘기기 = "패스" 도 허용)
     * fromSequence 가 지금 차례와 다르면 이미 처리된 중복 요청이므로 아무것도 바꾸지 않는다 (null 이면 검사하지 않음).
     */
    public void moveToNextQuestion(Integer fromSequence, LocalDateTime now) {
        if (fromSequence != null && (status == SessionStatus.FINISHED || fromSequence != currentSequence)) {
            return;
        }
        if (status == SessionStatus.FINISHED) {
            throw new BusinessException(ErrorCode.SESSION_ALREADY_FINISHED);
        }
        if (currentSequence >= items.size()) {
            finish(now);
        } else {
            currentSequence++;
        }
    }

    public void finish(LocalDateTime now) {
        this.status = SessionStatus.FINISHED;
        this.finishedAt = now;
    }

    public boolean isOwnedBy(Long requestingMemberId) {
        return memberId.equals(requestingMemberId);
    }

    public List<QuestionCategory> getSelectedCategoryList() {
        return Arrays.stream(selectedCategories.split(",")).filter(name -> !name.isBlank()).map(QuestionCategory::valueOf).toList();
    }

    /** 세션을 열 때 넘겨주는 "질문 + 답변 방식" 한 쌍 */
    public record PlannedQuestion(Question question, AnswerMode answerMode) {
    }
}
