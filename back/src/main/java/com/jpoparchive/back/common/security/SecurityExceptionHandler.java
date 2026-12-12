package com.jpoparchive.back.common.security;

import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

// 공통 보안 예외 처리
@Component
@RequiredArgsConstructor
public class SecurityExceptionHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;


    // 미인증 사용자의 접근 처리
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {

        writeErrorResponse(response, ErrorCode.UNAUTHORIZED);
    }


    // 접근 권한 오류 처리
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        // CSRF 토큰 오류
        if (exception instanceof CsrfException) {
            writeErrorResponse(
                    response,
                    ErrorCode.INVALID_CSRF_TOKEN
            );
            return;
        }

        writeErrorResponse(response, ErrorCode.FORBIDDEN);
    }


    // 공통 오류 응답 반환
    public void writeErrorResponse(
            HttpServletResponse response,
            ErrorCode errorCode
    ) throws IOException {

        response.setStatus(errorCode.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        response.getWriter().write(
                jsonMapper.writeValueAsString(
                        ApiResponse.fail(
                                errorCode.name(),
                                errorCode.getMessage()
                        )
                )
        );
    }
}