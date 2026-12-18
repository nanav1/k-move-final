package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.service.AdminMemberService;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.entity.MemberStatus;
import com.jpoparchive.back.member.security.MemberPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminMemberController {

    private final AdminMemberService memberService;

    @GetMapping
    public ApiResponse<AdminMemberService.MemberList> getMembers(
            @AuthenticationPrincipal MemberPrincipal principal,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(memberService.getMembers(principal, keyword, page, limit));
    }

    @PatchMapping("/{id:[0-9]+}/status")
    public ApiResponse<AdminMemberService.Item> updateStatus(
            @AuthenticationPrincipal MemberPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest request
    ) {
        return ApiResponse.success(memberService.changeStatus(principal, id, request.status()));
    }

    public record StatusRequest(@NotNull MemberStatus status) {}
}