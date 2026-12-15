package com.jpoparchive.back.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 닉네임 변경 요청 데이터
public record UpdateMemberRequest(

        @NotBlank(message = "닉네임을 입력해주세요.")
        @Size(min = 2, max = 20,
                message = "닉네임은 2~20자여야 합니다.")
        String nickname

) {}