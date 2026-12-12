package com.jpoparchive.back.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// 이메일 인증번호 검증 요청
public record VerifyEmailRequest(

        @NotBlank(message = "인증번호를 입력해주세요.")
        @Pattern(
                regexp = "^[0-9]{6}$",
                message = "인증번호는 숫자 6자리입니다."
        )
        String code

) {}