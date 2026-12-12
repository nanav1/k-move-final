package com.jpoparchive.back.member.security;

import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.repository.MemberRepository;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

// 회원 인증 정보 검증
@Component
public class MemberAuthenticationProvider implements AuthenticationProvider {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final String dummyPasswordHash;

    public MemberAuthenticationProvider(
            MemberRepository memberRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password");
    }


    // 회원 인증
    @Override
    public Authentication authenticate(Authentication authentication) {

        String email = authentication.getName()
                .trim()
                .toLowerCase(Locale.ROOT);

        String password = authentication.getCredentials() == null
                ? ""
                : authentication.getCredentials().toString();

        // 입력값 검증
        if (email.isBlank()
                || email.length() > 255
                || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new BadCredentialsException(
                    ErrorCode.INVALID_CREDENTIALS.getMessage()
            );
        }

        // 회원 조회
        Member member = memberRepository.findByEmail(email)
                .orElse(null);

        // 미등록 이메일의 응답 시간 차이 완화
        if (member == null) {
            passwordEncoder.matches(password, dummyPasswordHash);

            throw new BadCredentialsException(
                    ErrorCode.INVALID_CREDENTIALS.getMessage()
            );
        }

        // 비밀번호 확인
        if (!passwordEncoder.matches(
                password,
                member.getPasswordHash()
        )) {
            throw new BadCredentialsException(
                    ErrorCode.INVALID_CREDENTIALS.getMessage()
            );
        }

        // 계정 활성화 상태 확인
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new LockedException(
                    ErrorCode.ACCOUNT_SUSPENDED.getMessage()
            );
        }

        // 이메일 미인증 회원 확인
        if (!member.isEmailVerified()) {

            throw new EmailNotVerifiedException(member.getId());
        }

        // 로그인 회원 식별 정보
        MemberPrincipal principal = new MemberPrincipal(
                member.getId(),
                member.getEmail()
        );

        // 인증 완료 객체 반환
        return UsernamePasswordAuthenticationToken.authenticated(
                principal,
                null,
                List.of(new SimpleGrantedAuthority(
                        "ROLE_" + member.getRole().name()
                ))
        );
    }


    // 지원하는 인증방식 확인
    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class
                .isAssignableFrom(authentication);
    }
}