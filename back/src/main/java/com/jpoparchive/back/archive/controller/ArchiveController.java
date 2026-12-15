package com.jpoparchive.back.archive.controller;

import com.jpoparchive.back.archive.dto.ArchiveResponse;
import com.jpoparchive.back.archive.service.ArchiveService;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.security.core.annotation
        .AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/archive")
@RequiredArgsConstructor
public class ArchiveController {

    private final ArchiveService archiveService;


    // 1. 개인 활동 통계 조회
    @GetMapping("/stats")
    public ApiResponse<ArchiveResponse.Stats>
    getStats(

            @AuthenticationPrincipal
            MemberPrincipal principal

    ) {

        return ApiResponse.success(
                archiveService.getStats(principal)
        );
    }


    // 2. 예정 공연·예매 조회
    @GetMapping("/upcoming")
    public ApiResponse<ArchiveResponse.Upcoming>
    getUpcoming(

            @AuthenticationPrincipal
            MemberPrincipal principal

    ) {

        return ApiResponse.success(
                archiveService.getUpcoming(
                        principal
                )
        );
    }


    // 3. 개인 기록 검색 및 조회
    @GetMapping("/records")
    public ApiResponse<ArchiveResponse.Records>
    getRecords(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @RequestParam(defaultValue = "ALL")
            String type,

            @RequestParam(required = false)
            String keyword,

            @RequestParam(required = false)
            Boolean isPublic,

            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE
            )
            LocalDate toDate,

            @RequestParam(defaultValue = "LATEST")
            String sort

    ) {

        return ApiResponse.success(

                archiveService.getRecords(

                        principal,

                        type,

                        keyword,

                        isPublic,

                        fromDate,

                        toDate,

                        sort
                )
        );
    }
}