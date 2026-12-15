package com.interviewcoach.global.error;

import lombok.Getter;

/** 예상 가능한 업무 규칙 위반을 나타내는 예외. GlobalExceptionHandler 가 ErrorCode 에 맞는 HTTP 응답으로 바꾼다. */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
