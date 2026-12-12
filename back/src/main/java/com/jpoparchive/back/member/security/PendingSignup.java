package com.jpoparchive.back.member.security;

import java.io.Serializable;
import java.time.LocalDateTime;

// 임시 회원가입 세션 정보
public record PendingSignup(
        Long memberId,
        LocalDateTime expiresAt
) implements Serializable {

    public static final String SESSION_KEY = "PENDING_SIGNUP";


    // 임시 회원가입 세션 만료 여부 확인
    public boolean isExpired() {
        return !LocalDateTime.now().isBefore(expiresAt);
    }
}