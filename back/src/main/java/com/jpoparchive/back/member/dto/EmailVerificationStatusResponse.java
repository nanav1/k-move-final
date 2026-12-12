package com.jpoparchive.back.member.dto;

// 이메일 인증 대기 상태 응답
public record EmailVerificationStatusResponse(

        String email,
        Long expiresAt,
        boolean verificationBlocked

) {}