package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.dto.AdminConcertUpdateRequest;
import com.jpoparchive.back.admin.service.AdminConcertDetailService;
import com.jpoparchive.back.admin.service.AdminConcertQueryService;
import com.jpoparchive.back.admin.service.AdminConcertUpdateService;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.jpoparchive.back.admin.dto.AdminConcertCreateRequest;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/admin/concerts")
@RequiredArgsConstructor
public class AdminConcertController {

    private final AdminConcertQueryService queryService;
    private final AdminConcertDetailService detailService;
    private final AdminConcertUpdateService updateService;

    @GetMapping
    public ApiResponse<AdminConcertQueryService.ListResponse> getConcerts(
            @RequestParam(defaultValue = "ALL") String filter
    ) {
        return ApiResponse.success(queryService.getConcerts(filter));
    }

    @GetMapping("/{concertId:[0-9]+}")
    public ApiResponse<AdminConcertDetailService.DetailResponse> getConcert(
            @PathVariable Integer concertId
    ) {
        return ApiResponse.success(detailService.getDetail(concertId));
    }

    @PutMapping("/{concertId:[0-9]+}")
    public ApiResponse<AdminConcertUpdateRequest.Result> updateConcert(
            @PathVariable Integer concertId,
            @AuthenticationPrincipal MemberPrincipal principal,
            @Valid @RequestBody AdminConcertUpdateRequest request
    ) {
        return ApiResponse.success(updateService.update(concertId, principal, request));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminConcertUpdateRequest.Result> createConcert(
            @AuthenticationPrincipal MemberPrincipal principal,
            @Valid @RequestBody AdminConcertCreateRequest request
    ) {
        return ApiResponse.success(updateService.create(principal, request));
    }
}