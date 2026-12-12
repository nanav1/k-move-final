package com.jpoparchive.back.dev.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.dev.service.DevAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.Map;

// 개발용 인증 API
@RestController
@RequestMapping("/api/dev")
@Profile("dev & !prod")
@ConditionalOnProperty(
        name = "app.dev-auth.enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
public class DevAuthController {

    private final DevAuthService devAuthService;

    // 개발 모드 활성화 여부
    @GetMapping("/status")
    public ApiResponse<Map<String, Boolean>> status() {
        return ApiResponse.success(
                Map.of("enabled", true)
        );
    }

    // CSRF 토큰 조회
    @GetMapping("/auth/csrf")
    public ApiResponse<Map<String, String>> csrf(CsrfToken token) {
        return ApiResponse.success(Map.of(
                "headerName", token.getHeaderName(),
                "token", token.getToken()
        ));
    }

    // 개발용 간편 로그인
    @PostMapping("/auth/login")
    public ApiResponse<DevAuthService.DevMember> login(
            @Valid @RequestBody LoginRequest body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return ApiResponse.success(
                devAuthService.login(
                        body.role(),
                        request,
                        response
                )
        );
    }

    // 로그인 요청 DTO
    public record LoginRequest(
            @NotNull DevAuthService.Role role
    ) {}

    // 현재 로그인 계정 조회
    @GetMapping("/auth/me")
    public ResponseEntity<ApiResponse<DevAuthService.DevMember>> me(
            Authentication authentication
    ) {

        var member = devAuthService.getCurrentMember(authentication);

        if (member == null) {
            return ResponseEntity.status(401)
                    .body(ApiResponse.fail("로그인이 필요합니다."));
        }

        return ResponseEntity.ok(
                ApiResponse.success(member)
        );
    }
}