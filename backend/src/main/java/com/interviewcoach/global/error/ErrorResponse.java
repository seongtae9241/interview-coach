package com.interviewcoach.global.error;

/**
 * 모든 오류 응답의 모양: { "code": "LOGIN_FAILED", "message": "..." }
 * 프런트는 code 로 분기하고 message 를 그대로 토스트에 띄운다.
 */
public record ErrorResponse(String code, String message) {

    public static ErrorResponse of(ErrorCode errorCode) {
        return new ErrorResponse(errorCode.name(), errorCode.getMessage());
    }

    public static ErrorResponse of(ErrorCode errorCode, String detailMessage) {
        return new ErrorResponse(errorCode.name(), detailMessage);
    }
}
