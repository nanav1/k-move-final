package com.jpoparchive.back.common.exception;

import org.springframework.http.HttpStatus;

// 공통 오류코드
public enum ErrorCode {
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),                              //400
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),                          //401
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),                               //403
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 정보를 찾을 수 없습니다."),                       //404
    CONFLICT(HttpStatus.CONFLICT, "중복된 데이터가 존재합니다."),                             //409
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "요청 횟수를 초과했습니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),     //500
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "현재 서비스를 이용할 수 없습니다.");  //503

    private final HttpStatus status; // HTTP 상태코드
    private final String message;    // 오류 메시지

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}