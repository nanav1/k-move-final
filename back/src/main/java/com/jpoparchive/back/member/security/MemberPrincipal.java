package com.jpoparchive.back.member.security;

import java.io.Serializable;
import java.security.Principal;

// 로그인 회원 식별 정보
public record MemberPrincipal(

        Long id,       // 회원 식별자
        String email   // 이메일

) implements Principal, Serializable {

    @Override
    public String getName() {
        return email;
    }
}