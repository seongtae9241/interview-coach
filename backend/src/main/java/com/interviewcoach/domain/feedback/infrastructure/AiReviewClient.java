package com.interviewcoach.domain.feedback.infrastructure;

/**
 * AI 첨삭 기능의 경계(인터페이스). 서비스 계층은 Claude 인지 다른 모델인지 모른 채 이 인터페이스만 쓴다.
 * → 모델을 바꾸거나 테스트에서 가짜 구현을 넣기 쉽다 (DIP).
 */
public interface AiReviewClient {

    AnswerReviewOutput reviewAnswer(AnswerReviewInput reviewInput);

    StudyPlanOutput createStudyPlan(StudyPlanInput studyPlanInput);

    /** 응답에 함께 저장할 모델 이름 */
    String modelName();
}
