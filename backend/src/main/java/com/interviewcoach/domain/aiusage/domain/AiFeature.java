package com.interviewcoach.domain.aiusage.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * AI 를 쓰는 기능과, 호출을 시작하기 전에 예산에서 미리 잡아 두는 금액(micro USD).
 *
 * <p>미리 잡는 금액은 "보통 한 번에 드는 비용보다 조금 넉넉한 값"이다. 호출이 끝나면 실제 비용으로 바꿔 정산한다.
 * 남은 예산이 이 금액보다 적으면 호출을 시작하지 않으므로, 한 사람이 예산을 크게 넘겨 쓰지 못한다.
 * (Opus 5.5 기준: 입력 100만 토큰 4달러, 출력 100만 토큰 20달러. 출력에는 모델이 생각한 토큰도 포함된다)
 */
@Getter
@RequiredArgsConstructor
public enum AiFeature {

    /** 답변 첨삭: 질문·모범답안·내 답변 입력 몇천 토큰 + 첨삭 결과 출력 */
    ANSWER_REVIEW("답변 첨삭", 100_000L),
    /** 학습 계획: 약점 통계와 답변 몇 개를 읽고 7일 계획을 쓴다 */
    STUDY_PLAN("학습 계획", 150_000L),
    /** 회사 분석: 웹 검색(1회 0.01달러)과 검색 결과 읽기가 들어가 가장 비싸다 */
    COMPANY_RESEARCH("회사 분석", 500_000L),
    /** 임원 면접 답변 평가: 캐시된 평가 기준 + 지금까지의 대화 + 답변을 읽고 평가·다음 질문을 쓴다 (보통 0.05~0.1달러) */
    EXECUTIVE_TURN("임원 면접 답변 평가", 150_000L),
    /** 임원 면접 추천 답변 검증: 같은 기준(캐시)으로 추천 답변 하나만 다시 채점한다. 출력이 짧다 */
    EXECUTIVE_EXAMPLE_CHECK("임원 면접 추천 답변 검증", 80_000L),
    /** 임원 면접 종합 평가: 면접 전체 기록을 읽고 12개 항목 평가를 쓴다 */
    EXECUTIVE_REPORT("임원 면접 종합 평가", 250_000L);

    private final String displayName;
    private final long reservationMicroUsd;
}
