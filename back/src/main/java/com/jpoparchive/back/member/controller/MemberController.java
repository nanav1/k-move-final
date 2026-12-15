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
import com.jpoparchive.back.member.dto.DeleteMemberRequest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;

import com.jpoparchive.back.member.service.ProfileImageService;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;

// 회원 정보 관리 API
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final ProfileImageService profileImageService;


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
    // 회원 탈퇴 API
    @DeleteMapping("/me")
    public ApiResponse<Void> deleteMe(

            @AuthenticationPrincipal MemberPrincipal principal,

            @Valid @RequestBody DeleteMemberRequest request,

            HttpServletRequest httpRequest,

            HttpServletResponse httpResponse

    ) {

        // 1. 회원 정보 삭제
        memberService.deleteMe(principal, request);

        // 2. 현재 로그인 인증 정보 가져오기
        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        // 3. 로그인 세션 종료
        new SecurityContextLogoutHandler()
                .logout(
                        httpRequest,
                        httpResponse,
                        authentication
                );

        // 4. 세션 쿠키 삭제
        new CookieClearingLogoutHandler("JSESSIONID")
                .logout(
                        httpRequest,
                        httpResponse,
                        authentication
                );

        // 5. 회원 탈퇴 성공 응답
        return ApiResponse.success(null);
    }
    // 프로필 사진 등록 및 변경
    @PostMapping(
            value = "/me/profile-image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ApiResponse<Void> updateProfileImage(

            @AuthenticationPrincipal MemberPrincipal principal,

            @RequestParam("file") MultipartFile file

    ) {

        profileImageService.update(principal, file);

        return ApiResponse.success(null);
    }


    // 프로필 사진 삭제
    @DeleteMapping("/me/profile-image")
    public ApiResponse<Void> deleteProfileImage(

            @AuthenticationPrincipal MemberPrincipal principal

    ) {

        profileImageService.delete(principal);

        return ApiResponse.success(null);
    }


    // 프로필 사진 조회
    @GetMapping("/profile-images/{key}")
    public ResponseEntity<byte[]> getProfileImage(

            @PathVariable String key

    ) {

        byte[] image = profileImageService.get(key);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        profileImageService.contentType(key)))
                .cacheControl(CacheControl.noStore())
                .body(image);
    }
}