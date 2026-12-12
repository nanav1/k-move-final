package com.jpoparchive.back.member.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.MemberResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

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
}