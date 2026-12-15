package com.jpoparchive.back.member.dto;

import jakarta.validation.constraints.NotBlank;

// 회원 탈퇴 요청
public record DeleteMemberRequest(

        // 본인 확인을 위한 현재 비밀번호
        @NotBlank(message = "현재 비밀번호를 입력해주세요.")
        String currentPassword

) {}