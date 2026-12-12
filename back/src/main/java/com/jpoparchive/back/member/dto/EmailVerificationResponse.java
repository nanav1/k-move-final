package com.jpoparchive.back.member.dto;

// 이메일 인증번호 발급 응답
public record EmailVerificationResponse(

        long expiresAt

) {}