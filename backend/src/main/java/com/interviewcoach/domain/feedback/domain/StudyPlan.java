package com.interviewcoach.domain.feedback.domain;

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
 * AI 가 만든 학습 계획. 화면 구조가 자주 바뀔 수 있는 결과라 JSON 원문 그대로 저장한다.
 */
@Getter
@Entity
@Table(name = "study_plan")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudyPlan extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "plan_json", nullable = false, columnDefinition = "text")
    private String planJson;

    @Column(name = "model_name", nullable = false, length = 60)
    private String modelName;

    public static StudyPlan create(Long memberId, String planJson, String modelName) {
        StudyPlan studyPlan = new StudyPlan();
        studyPlan.memberId = memberId;
        studyPlan.planJson = planJson;
        studyPlan.modelName = modelName;
        return studyPlan;
    }
}
