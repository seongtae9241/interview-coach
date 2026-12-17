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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 임원 면접 1회.
 *
 * <p>설정(회사·직무·내 배경·피드백 방식·압박 강도·본 질문 수)과 진행 상태, 최종 평가를 함께 보관한다.
 * 질문과 답변은 ExecutiveTurn / ExecutiveAnswer 에 따로 쌓인다.
 *
 * <p>busyUntil: AI 가 답변을 평가하는 동안(수십 초) 같은 면접에 요청이 겹치지 않게 거는 짧은 잠금.
 * 버튼을 두 번 누르거나 탭 두 개에서 동시에 보내도 AI 를 두 번 부르지(=예산을 두 번 쓰지) 않는다.
 * 서버가 도중에 꺼져도 시간이 지나면 저절로 풀린다.
 */
@Getter
@Entity
@Table(name = "executive_interview")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExecutiveInterview extends BaseTimeEntity {

    private static final Duration BUSY_LOCK = Duration.ofMinutes(3);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "company_name", nullable = false, length = 60)
    private String companyName;

    @Column(name = "position_name", length = 60)
    private String positionName;

    /** 지원자가 적은 경력·경험 요약. 개선 답변 예시는 여기와 실제 답변에 있는 사실만 쓴다 */
    @Column(name = "background_text", columnDefinition = "text")
    private String backgroundText;

    /** 회사 분석 결과·공식 인재상에서 뽑은 맥락 (면접 시작 때 한 번 만들어 고정 → 프롬프트 캐시가 잘 맞는다) */
    @Column(name = "company_context", columnDefinition = "text")
    private String companyContext;

    @Enumerated(EnumType.STRING)
    @Column(name = "feedback_mode", nullable = false, length = 20)
    private FeedbackMode feedbackMode;

    /** 1 부드럽게 / 2 보통 / 3 압박. 꼬리 질문 수와 말투가 달라진다 */
    @Column(name = "pressure_level", nullable = false)
    private int pressureLevel;

    /** 본 질문 수 (자기소개 포함) */
    @Column(name = "planned_main_questions", nullable = false)
    private int plannedMainQuestions;

    /** 지난 면접에서 약했던 역량 코드. 이번 면접에서 이 역량을 보는 질문을 우선 고른다 */
    @Convert(converter = StringListJsonConverter.class)
    @Column(name = "focus_competencies", nullable = false, columnDefinition = "text")
    private List<String> focusCompetencies = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExecutiveInterviewStatus status;

    @Column(name = "busy_until")
    private LocalDateTime busyUntil;

    /** 실전 점수: 각 질문의 첫 답변만으로 계산 (실제 면접에는 다시 답하기가 없으므로 이것이 기준) */
    @Column(name = "first_attempt_score")
    private Integer firstAttemptScore;

    /** 연습 후 점수: 각 질문에서 가장 좋았던 답변으로 계산 (다시 답하며 얼마나 나아졌는지) */
    @Column(name = "best_attempt_score")
    private Integer bestAttemptScore;

    @Column(name = "competency_scores_json", columnDefinition = "text")
    private String competencyScoresJson;

    @Column(name = "final_report_json", columnDefinition = "text")
    private String finalReportJson;

    @Column(name = "model_name", length = 60)
    private String modelName;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    public static ExecutiveInterview start(Long memberId, String companyName, String positionName, String backgroundText,
                                           String companyContext, FeedbackMode feedbackMode, int pressureLevel,
                                           int plannedMainQuestions, List<String> focusCompetencies) {
        ExecutiveInterview interview = new ExecutiveInterview();
        interview.memberId = memberId;
        interview.companyName = companyName;
        interview.positionName = positionName;
        interview.backgroundText = backgroundText;
        interview.companyContext = companyContext;
        interview.feedbackMode = feedbackMode;
        interview.pressureLevel = pressureLevel;
        interview.plannedMainQuestions = plannedMainQuestions;
        interview.focusCompetencies = new ArrayList<>(focusCompetencies);
        interview.status = ExecutiveInterviewStatus.IN_PROGRESS;
        return interview;
    }

    public boolean isOwnedBy(Long requestingMemberId) {
        return memberId.equals(requestingMemberId);
    }

    public boolean isFinished() {
        return status == ExecutiveInterviewStatus.FINISHED;
    }

    /** 평가를 지금 보여 줘도 되는가 (실전 모드는 끝난 뒤에만) */
    public boolean canRevealEvaluations() {
        return feedbackMode == FeedbackMode.IMMEDIATE || isFinished();
    }

    /** 같은 질문에 다시 답할 수 있는 최대 횟수 */
    public int maxAttemptsPerTurn() {
        return feedbackMode == FeedbackMode.IMMEDIATE ? 3 : 1;
    }

    /** plannedMainQuestions 값: 본 질문 수를 정하지 않고 면접관이 평가 근거로 끝낼 때를 정한다. 0보다 크면 예전 방식(개수 고정)으로 시작한 면접 */
    public static final int ADAPTIVE = 0;

    /**
     * 검증 장부(verification)가 없던 예전 평가에만 쓰는 꼬리 질문 한도: 부드럽게 1, 보통 2, 압박 3.
     * 지금은 개수가 아니라 "아직 확인할 의문이 남았는가"로 정한다 (TopicLedger).
     */
    public int legacyMaxFollowUpsPerMain() {
        return pressureLevel;
    }

    /** AI 호출 전에 잠근다. 이미 잠겨 있으면 false */
    public boolean tryMarkBusy(LocalDateTime now) {
        if (busyUntil != null && busyUntil.isAfter(now)) {
            return false;
        }
        busyUntil = now.plus(BUSY_LOCK);
        return true;
    }

    public void releaseBusy() {
        busyUntil = null;
    }

    public void finish(int firstAttemptScore, int bestAttemptScore, String competencyScoresJson, String finalReportJson,
                       String modelName, LocalDateTime now) {
        this.status = ExecutiveInterviewStatus.FINISHED;
        this.firstAttemptScore = firstAttemptScore;
        this.bestAttemptScore = bestAttemptScore;
        this.competencyScoresJson = competencyScoresJson;
        this.finalReportJson = finalReportJson;
        this.modelName = modelName;
        this.finishedAt = now;
        this.busyUntil = null;
    }
}
