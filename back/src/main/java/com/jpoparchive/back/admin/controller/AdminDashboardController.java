package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.service.AdminDashboardService;
import com.jpoparchive.back.common.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    @GetMapping
    public ApiResponse<AdminDashboardService.Response> getDashboard() {
        return ApiResponse.success(dashboardService.getDashboard());
    }
}