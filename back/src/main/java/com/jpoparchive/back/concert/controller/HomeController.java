package com.jpoparchive.back.concert.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.concert.dto.response.HomeSummaryResponse;
import com.jpoparchive.back.concert.service.HomeSummaryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/home")
public class HomeController {

    private final HomeSummaryService homeSummaryService;

    @GetMapping("/summary")
    public ApiResponse<HomeSummaryResponse> getHomeSummary() {

        return ApiResponse.success(
                homeSummaryService.getHomeSummary()
        );
    }
}