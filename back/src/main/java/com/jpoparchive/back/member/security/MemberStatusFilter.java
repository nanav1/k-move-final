package com.jpoparchive.back.member.security;

import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.security.SecurityExceptionHandler;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

// 로그인 회원의 이용 상태 검증
@RequiredArgsConstructor
public class MemberStatusFilter extends OncePerRequestFilter {

    private final MemberRepository memberRepository;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityExceptionHandler securityExceptionHandler;


    // 회원 이용 상태 검증
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // 현재 인증 정보 조회
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // 실제 로그인 회원만 이용 상태 검증
        if (authentication == null
                || !authentication.isAuthenticated()
                || !(authentication.getPrincipal()
                instanceof MemberPrincipal principal)) {

            filterChain.doFilter(request, response);
            return;
        }

        // 현재 회원 정보 조회
        Member member;

        try {
            member = memberRepository.findById(principal.id())
                    .orElse(null);

        } catch (DataAccessException e) {
            securityExceptionHandler.writeErrorResponse(
                    response,
                    ErrorCode.SERVICE_UNAVAILABLE
            );
            return;
        }

        // 삭제된 계정
        if (member == null) {
            invalidateSession(
                    request, response, authentication,
                    ErrorCode.UNAUTHORIZED
            );
            return;
        }

        // 이용 정지 계정
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            invalidateSession(
                    request, response, authentication,
                    ErrorCode.ACCOUNT_SUSPENDED
            );
            return;
        }

        // 이메일 미인증 계정
        if (!member.isEmailVerified()) {
            invalidateSession(
                    request, response, authentication,
                    ErrorCode.EMAIL_NOT_VERIFIED
            );
            return;
        }

        // 정상 회원의 요청 처리
        filterChain.doFilter(request, response);
    }


    // 유효하지 않은 회원의 세션 제거
    private void invalidateSession(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication,
            ErrorCode errorCode
    ) throws IOException {

        SecurityContextLogoutHandler logoutHandler =
                new SecurityContextLogoutHandler();

        logoutHandler.setSecurityContextRepository(
                securityContextRepository
        );

        logoutHandler.logout(request, response, authentication);

        new CookieClearingLogoutHandler("JSESSIONID")
                .logout(request, response, authentication);

        securityExceptionHandler.writeErrorResponse(
                response,
                errorCode
        );
    }
}