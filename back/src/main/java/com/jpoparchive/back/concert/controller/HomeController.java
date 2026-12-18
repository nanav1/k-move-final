package com.jpoparchive.back.concert.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.concert.dto.response.HomeSummaryResponse;
import com.jpoparchive.back.concert.service.HomeSummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.jpoparchive.back.member.security.MemberPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/home")
public class HomeController {

    private final HomeSummaryService homeSummaryService;

    @GetMapping("/summary")
    public ApiResponse<HomeSummaryResponse> getHomeSummary(
            @AuthenticationPrincipal MemberPrincipal principal
    ) {
        return ApiResponse.success(
                homeSummaryService.getHomeSummary(
                        principal == null ? null : principal.id()
                )
        );
    }
}