package com.jpoparchive.back.member.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.security.SessionAuthService;
import com.jpoparchive.back.member.dto.MemberResponse;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.member.security.PendingSignup;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SignupCompletionService {

    private final MemberRepository memberRepository;
    private final SessionAuthService sessionAuthService;


    // 이메일 인증 확인 및 자동 로그인
    public MemberResponse complete(
            HttpServletRequest request,
            HttpServletResponse response
    ) {

        // 기존 로그인 상태에서 계정 전환 방지
        Authentication current =
                SecurityContextHolder.getContext().getAuthentication();

        if (current != null
                && current.isAuthenticated()
                && !(current instanceof AnonymousAuthenticationToken)) {

            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 기존 세션 확인
        HttpSession session = request.getSession(false);

        if (session == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 임시 회원가입 정보 확인
        Object attribute = session.getAttribute(
                PendingSignup.SESSION_KEY
        );

        if (!(attribute instanceof PendingSignup pending)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 임시 회원가입 세션 만료 확인
        if (pending.isExpired()) {

            session.removeAttribute(PendingSignup.SESSION_KEY);

            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 회원 정보 조회
        Member member = memberRepository
                .findById(pending.memberId())
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.UNAUTHORIZED)
                );

        // 이용 정지 회원 차단
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        // 이메일 인증 대기 중
        if (!member.isEmailVerified()) {
            return null;
        }

        // 회원 인증 정보 생성
        MemberPrincipal principal = new MemberPrincipal(
                member.getId(),
                member.getEmail()
        );

        // 인증 객체 생성
        Authentication authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        principal,
                        null,
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + member.getRole().name()
                                )
                        )
                );

        // 정식 로그인 세션 발급
        sessionAuthService.login(
                authentication,
                request,
                response
        );

        return MemberResponse.from(member);
    }
}