package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.dto.AdminActionResponse;
import com.jpoparchive.back.admin.service.AdminActionService;

import com.jpoparchive.back.common.response.ApiResponse;

import com.jpoparchive.back.member.security.MemberPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation
        .AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/action-logs")
@RequiredArgsConstructor
public class AdminActionController {

    private final AdminActionService actionService;


    // 관리자 작업 이력 조회 API
    @GetMapping
    public ApiResponse<AdminActionResponse.ListResponse>
    getActionLogs(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @RequestParam(defaultValue = "1")
            int page,

            @RequestParam(defaultValue = "20")
            int limit
    ) {

        return ApiResponse.success(

                actionService.getActionLogs(

                        principal,

                        page,

                        limit
                )
        );
    }
}