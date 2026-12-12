package com.jpoparchive.back.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;

// 공통 세션 인증 처리
@Service
@RequiredArgsConstructor
public class SessionAuthService {

    private final SecurityContextRepository securityContextRepository;

    // 인증 정보 세션 저장
    public void login(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response
    ) {

        // 유효하지 않은 인증 정보 차단
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new IllegalArgumentException("유효하지 않은 인증 정보입니다.");
        }

        // 기존 세션 제거
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        // 신규 세션 생성
        request.getSession(true);

        // 인증 컨텍스트 생성
        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        // 현재 인증 상태 설정
        SecurityContextHolder.setContext(context);

        // 세션에 인증 정보 저장
        securityContextRepository.saveContext(
                context,
                request,
                response
        );
    }
}