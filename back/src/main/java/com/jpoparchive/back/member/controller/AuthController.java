package com.jpoparchive.back.member.controller;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.*;
import com.jpoparchive.back.member.security.PendingSignup;
import com.jpoparchive.back.member.service.AuthService;
import com.jpoparchive.back.member.service.EmailVerificationService;
import com.jpoparchive.back.member.service.SignupCompletionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

// 회원 인증 API
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;
    private final SignupCompletionService signupCompletionService;


    // CSRF 토큰 조회
    @GetMapping("/csrf")
    public ApiResponse<Map<String, String>> csrf(
            CsrfToken csrfToken
    ) {

        return ApiResponse.success(
                Map.of(
                        "headerName", csrfToken.getHeaderName(),
                        "token", csrfToken.getToken()
                )
        );
    }


    // 회원가입
    @PostMapping("/signup")
    public ApiResponse<EmailVerificationResponse> signup(
            @Valid @RequestBody SignupRequest request,
            HttpServletRequest httpRequest
    ) {

        // 회원 정보 저장
        Long memberId = authService.signup(request);

        // 임시 회원가입 세션 생성
        HttpSession session = httpRequest.getSession(true);

        httpRequest.changeSessionId();

        // 임시 회원가입 정보 저장
        session.setAttribute(
                PendingSignup.SESSION_KEY,
                new PendingSignup(
                        memberId,
                        LocalDateTime.now().plusMinutes(30)
                )
        );

        // 인증번호 발송 및 만료 시각 반환
        return ApiResponse.success(
                emailVerificationService.sendVerificationEmail(memberId)
        );
    }


    // 이메일 인증 및 자동 로그인
    @PostMapping("/verify-email")
    public ApiResponse<MemberResponse> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {

        PendingSignup pending = requirePendingSignup(httpRequest);

        // 이메일 인증번호 검증
        emailVerificationService.verifyEmail(
                pending.memberId(),
                request.code()
        );

        // 자동 로그인 및 회원 정보 반환
        return ApiResponse.success(
                signupCompletionService.complete(
                        httpRequest,
                        httpResponse
                )
        );
    }


    // 이메일 인증번호 재발송
    @PostMapping("/resend-verification")
    public ApiResponse<EmailVerificationResponse> resendVerification(
            HttpServletRequest request
    ) {

        PendingSignup pending = requirePendingSignup(request);

        // 인증번호 재발송 및 만료 시각 반환
        return ApiResponse.success(
                emailVerificationService.sendVerificationEmail(
                        pending.memberId()
                )
        );
    }

    // 이메일 인증 대기 상태 조회
    @GetMapping("/verification-status")
    public ApiResponse<EmailVerificationStatusResponse> getVerificationStatus(
            HttpServletRequest request
    ) {

        PendingSignup pending = requirePendingSignup(request);

        return ApiResponse.success(
                emailVerificationService.getVerificationStatus(
                        pending.memberId()
                )
        );
    }

    // 임시 인증 세션 검증
    private PendingSignup requirePendingSignup(
            HttpServletRequest request
    ) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        Object attribute = session.getAttribute(
                PendingSignup.SESSION_KEY
        );

        if (!(attribute instanceof PendingSignup pending)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 임시 인증 세션 만료 확인
        if (pending.isExpired()) {

            session.removeAttribute(PendingSignup.SESSION_KEY);

            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        return pending;
    }

}