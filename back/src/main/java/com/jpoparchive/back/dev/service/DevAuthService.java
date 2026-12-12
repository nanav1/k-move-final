package com.jpoparchive.back.dev.service;

import com.jpoparchive.back.common.security.SessionAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;

import java.util.List;

// 개발용 간편 인증 서비스
@Service
@Profile("dev & !prod")
@ConditionalOnProperty(
        name = "app.dev-auth.enabled",
        havingValue = "true"
)
@RequiredArgsConstructor
public class DevAuthService {

    private final SessionAuthService sessionAuthService;

    // 개발용 계정 권한
    public enum Role {
        USER,
        ADMIN
    }

    // 개발용 회원 정보
    public record DevMember(
            Long id,
            String nickname,
            String email,
            boolean emailVerified,
            String role
    ) {}

    // 개발용 테스트 회원
    private static final DevMember DEV_USER =
            new DevMember(
                    -1L,
                    "user",
                    "user@sample.test",
                    true,
                    "USER"
            );

    // 개발용 테스트 관리자
    private static final DevMember DEV_ADMIN =
            new DevMember(
                    -2L,
                    "admin",
                    "admin@master.test",
                    true,
                    "ADMIN"
            );

    // 개발용 간편 로그인
    public DevMember login(
            Role role,
            HttpServletRequest request,
            HttpServletResponse response
    ) {

        DevMember member = switch (role) {
            case USER -> DEV_USER;
            case ADMIN -> DEV_ADMIN;
        };

        // Spring Security 인증 정보 생성
        var authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        member.email(),
                        null,
                        List.of(new SimpleGrantedAuthority(
                                "ROLE_" + member.role()
                        ))
                );

        // 공통 세션 인증 처리
        sessionAuthService.login(
                authentication,
                request,
                response
        );

        return member;
    }

    // 현재 개발용 로그인 계정 조회
    public DevMember getCurrentMember(Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        String email = authentication.getName();

        if (DEV_USER.email().equals(email)
                && authentication.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_USER"))) {
            return DEV_USER;
        }

        if (DEV_ADMIN.email().equals(email)
                && authentication.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            return DEV_ADMIN;
        }

        return null;
    }
}