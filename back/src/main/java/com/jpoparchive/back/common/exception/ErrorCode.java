package com.jpoparchive.back.common.exception;

import org.springframework.http.HttpStatus;

// 공통 오류코드
public enum ErrorCode {

    // 공통
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),                              //400
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요합니다."),                          //401
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),                               //403
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 정보를 찾을 수 없습니다."),                       //404
    CONFLICT(HttpStatus.CONFLICT, "중복된 데이터가 존재합니다."),                             //409
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "요청 횟수를 초과했습니다."),              //429
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했습니다."),     //500
    SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "현재 서비스를 이용할 수 없습니다."),  //503

    // 회원 인증
    EMAIL_DUPLICATED(HttpStatus.CONFLICT, "이미 등록된 이메일입니다."),                       //409
    NICKNAME_DUPLICATED(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),                   //409
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 일치하지 않습니다."),    //401
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "이메일 인증이 필요합니다."),                     //403
    ACCOUNT_SUSPENDED(HttpStatus.FORBIDDEN, "정지된 계정입니다."),                              //403

    INVALID_CSRF_TOKEN(HttpStatus.FORBIDDEN, "유효하지 않은 CSRF 토큰입니다."),                  //403

    // 이메일 인증
    INVALID_VERIFICATION_TOKEN(HttpStatus.BAD_REQUEST, "인증번호가 올바르지 않습니다."),        //400
    VERIFICATION_TOKEN_EXPIRED(HttpStatus.BAD_REQUEST, "인증번호가 만료되었습니다."),
    VERIFICATION_ATTEMPTS_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "인증번호 입력 횟수를 초과했습니다."), //400
    EMAIL_SEND_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "인증 메일 발송에 실패했습니다."),   //503

    // 이미지
    INVALID_IMAGE_TYPE(HttpStatus.BAD_REQUEST, "지원하지 않는 이미지 형식입니다."),
    EMPTY_IMAGE(HttpStatus.BAD_REQUEST, "비어 있는 이미지입니다."),
    IMAGE_SIZE_EXCEEDED(HttpStatus.BAD_REQUEST, "이미지는 장당 10MB 이하만 첨부할 수 있습니다."),
    STORAGE_QUOTA_EXCEEDED(HttpStatus.INSUFFICIENT_STORAGE, "서비스 이미지 저장 공간이 가득 찼습니다."),
    IMAGE_UPLOAD_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "이미지 업로드에 실패했습니다.");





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
