package com.jpoparchive.back.member.dto;

import com.jpoparchive.back.member.entity.Member;
import com.jpoparchive.back.member.entity.MemberRole;

// 회원 정보 응답
public record MemberResponse(

        Long id,                    // 회원 식별자
        String nickname,            // 닉네임
        String email,               // 이메일
        boolean emailVerified,      // 이메일 인증 여부
        MemberRole role,            // 회원 권한
        String profileImageUrl      // 프로필 이미지

) {

    // 회원 Entity를 응답 DTO로 변환
    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getNickname(),
                member.getEmail(),
                member.isEmailVerified(),
                member.getRole(),
                member.getProfileImageUrl()
        );
    }
}