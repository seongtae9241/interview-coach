package com.interviewcoach.domain.company.domain;

import com.interviewcoach.global.common.BaseTimeEntity;
import jakarta.persistence.Column;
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

/**
 * 회사 분석 1건. 사용자가 입력한 회사 이름·직무·공고·내 경험과, AI 가 웹을 조사해 만든 결과(JSON)를 함께 보관한다.
 * 결과 화면 구조가 바뀔 수 있어 결과는 JSON 원문 그대로 저장한다 (학습 계획과 같은 방식).
 */
@Getter
@Entity
@Table(name = "company_research")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CompanyResearch extends BaseTimeEntity {

    /** 이 시간이 지나도 끝나지 않은 조사는 서버 재시작 등으로 멈춘 것으로 본다 */
    private static final Duration STALE_AFTER = Duration.ofMinutes(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "company_name", nullable = false, length = 60)
    private String companyName;

    @Column(name = "position_name", length = 60)
    private String positionName;

    @Column(name = "job_posting", columnDefinition = "text")
    private String jobPosting;

    @Column(name = "my_experience", columnDefinition = "text")
    private String myExperience;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private CompanyResearchStatus status;

    @Column(name = "result_json", columnDefinition = "text")
    private String resultJson;

    @Column(name = "sources_json", columnDefinition = "text")
    private String sourcesJson;

    @Column(name = "model_name", length = 60)
    private String modelName;

    @Column(name = "failure_reason", length = 200)
    private String failureReason;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    public static CompanyResearch request(Long memberId, String companyName, String positionName, String jobPosting, String myExperience) {
        CompanyResearch research = new CompanyResearch();
        research.memberId = memberId;
        research.companyName = companyName;
        research.positionName = positionName;
        research.jobPosting = jobPosting;
        research.myExperience = myExperience;
        research.status = CompanyResearchStatus.PENDING;
        return research;
    }

    public void complete(String resultJson, String sourcesJson, String modelName, LocalDateTime now) {
        this.status = CompanyResearchStatus.DONE;
        this.resultJson = resultJson;
        this.sourcesJson = sourcesJson;
        this.modelName = modelName;
        this.completedAt = now;
    }

    public void fail(String userFacingReason, LocalDateTime now) {
        this.status = CompanyResearchStatus.FAILED;
        this.failureReason = userFacingReason;
        this.completedAt = now;
    }

    /** 조사 중인데 너무 오래됐으면 멈춘 것 (서버가 재시작되면 백그라운드 작업이 사라진다) */
    public boolean isStale(LocalDateTime now) {
        return status == CompanyResearchStatus.PENDING && getCreatedAt() != null && getCreatedAt().plus(STALE_AFTER).isBefore(now);
    }

    public boolean isOwnedBy(Long requestingMemberId) {
        return memberId.equals(requestingMemberId);
    }
}
