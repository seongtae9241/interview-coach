package com.interviewcoach.domain.executive.domain;

/**
 * 평가를 언제 보여 줄지.
 * IMMEDIATE       : 답하자마자 점수·좋은 점·고칠 점을 보여 주고, 같은 질문에 다시 답할 수 있다 (연습용, 기본값)
 * AFTER_INTERVIEW : 실전처럼 면접 중에는 평가를 숨기고 끝난 뒤 한꺼번에 보여 준다. 다시 답하기 없음
 */
public enum FeedbackMode {
    IMMEDIATE,
    AFTER_INTERVIEW
}
