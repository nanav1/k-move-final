package com.jpoparchive.back.common.exception;

// 공통 예외
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode; // 오류 코드

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
