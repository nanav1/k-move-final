package com.jpoparchive.back.member.security;

import lombok.Getter;
import org.springframework.security.authentication.DisabledException;

// 이메일 미인증 회원 예외
@Getter
public class EmailNotVerifiedException extends DisabledException {

    private final Long memberId;

    public EmailNotVerifiedException(Long memberId) {

        super("이메일 인증이 필요합니다.");

        this.memberId = memberId;
    }
}