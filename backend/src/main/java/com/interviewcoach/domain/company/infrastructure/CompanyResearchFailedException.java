package com.interviewcoach.domain.company.infrastructure;

/** 회사 분석 실패. 메시지는 사용자 화면에 그대로 보여 줄 수 있는 문장만 담는다 (키·내부 정보 금지). */
public class CompanyResearchFailedException extends RuntimeException {

    public CompanyResearchFailedException(String userFacingMessage) {
        super(userFacingMessage);
    }

    public CompanyResearchFailedException(String userFacingMessage, Throwable cause) {
        super(userFacingMessage, cause);
    }
}
