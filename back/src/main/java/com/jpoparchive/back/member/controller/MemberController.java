package com.jpoparchive.back.member.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.MemberResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.jpoparchive.back.member.dto.UpdateMemberRequest;
import jakarta.validation.Valid;
import com.jpoparchive.back.member.dto.ChangePasswordRequest;

// 회원 정보 관리 API
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;


    // 현재 로그인 회원 정보 조회
    @GetMapping("/me")
    public ApiResponse<MemberResponse> getMe(
            @AuthenticationPrincipal MemberPrincipal principal
    ) {

        return ApiResponse.success(
                memberService.getMe(principal)
        );
    }
    // 회원 정보 수정 (닉네임 변경)
    @PatchMapping("/me")
    public ApiResponse<MemberResponse> updateMe(

            @AuthenticationPrincipal MemberPrincipal principal,

            @Valid @RequestBody UpdateMemberRequest request

    ) {

        return ApiResponse.success(
                memberService.updateMe(principal, request)
        );
    }
    // 비밀번호 변경 API
    @PatchMapping("/me/password")
    public ApiResponse<Void> changePassword(

            @AuthenticationPrincipal MemberPrincipal principal,

            @Valid @RequestBody ChangePasswordRequest request

    ) {

        memberService.changePassword(principal, request);

        return ApiResponse.success(null);
    }
}