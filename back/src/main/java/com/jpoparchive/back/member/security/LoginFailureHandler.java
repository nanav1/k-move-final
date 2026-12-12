package com.jpoparchive.back.member.security;

import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import lombok.RequiredArgsConstructor;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

// 로그인 실패 처리
@Component
@RequiredArgsConstructor
public class LoginFailureHandler implements AuthenticationFailureHandler {

    private final JsonMapper jsonMapper;


    // 로그인 실패 응답
    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        // 기존 임시 인증 정보 제거
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.removeAttribute(PendingSignup.SESSION_KEY);
        }

        // 이메일 미인증 회원의 임시 인증 세션 생성
        if (exception instanceof EmailNotVerifiedException e) {

            session = request.getSession(true);

            request.changeSessionId();

            session.setAttribute(
                    PendingSignup.SESSION_KEY,
                    new PendingSignup(
                            e.getMemberId(),
                            LocalDateTime.now().plusMinutes(30)
                    )
            );
        }

        // 인증 예외에 따른 오류 코드 확인
        ErrorCode errorCode = resolveErrorCode(exception);

        // JSON 응답 설정
        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        // 공통 오류 응답 반환
        response.getWriter().write(
                jsonMapper.writeValueAsString(
                        ApiResponse.fail(
                                errorCode.name(),
                                errorCode.getMessage()
                        )
                )
        );
    }


    // 인증 예외를 공통 오류 코드로 변환
    private ErrorCode resolveErrorCode(
            AuthenticationException exception
    ) {

        // 이메일 또는 비밀번호 불일치
        if (exception instanceof BadCredentialsException) {
            return ErrorCode.INVALID_CREDENTIALS;
        }

        // 이용 정지 계정
        if (exception instanceof LockedException) {
            return ErrorCode.ACCOUNT_SUSPENDED;
        }

        // 이메일 미인증 계정
        if (exception instanceof DisabledException) {
            return ErrorCode.EMAIL_NOT_VERIFIED;
        }

        // 기타 인증 처리 오류
        return ErrorCode.INTERNAL_SERVER_ERROR;
    }
}