package com.interviewcoach.domain.feedback.infrastructure;

/**
 * AI 호출이 실패했음을 서비스 계층에 알리는 예외. 원인(외부 API 오류 문장)은 로그에만 남기고,
 * 사용자에게는 "잠시 사용할 수 없음" 만 보여 준다.
 */
public class AiReviewUnavailableException extends RuntimeException {

    public AiReviewUnavailableException(String reason, Throwable cause) {
        super(reason, cause);
    }

    public AiReviewUnavailableException(String reason) {
        super(reason);
    }
}
