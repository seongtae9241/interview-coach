package com.interviewcoach.domain.company.domain;

/** 회사 분석 진행 상태. 웹 조사에 1~3분이 걸려 요청과 결과를 나눠서 처리한다. */
public enum CompanyResearchStatus {
    /** 조사 중 (화면은 몇 초마다 상태를 다시 물어본다) */
    PENDING,
    /** 완료: result_json 에 결과가 있다 */
    DONE,
    /** 실패: failure_reason 에 사용자에게 보여 줄 이유가 있다 */
    FAILED
}
