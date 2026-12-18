package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.service.AdminCollectionService;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/concerts")
@RequiredArgsConstructor
public class AdminCollectionController {

    private final AdminCollectionService collectionService;

    @GetMapping("/collection-logs")
    public ApiResponse<AdminCollectionService.History> getHistory(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(collectionService.getHistory(page, limit));
    }

    @PostMapping("/collect")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<Accepted> collect(
            @AuthenticationPrincipal MemberPrincipal principal,
            @Valid @RequestBody CollectRequest request
    ) {
        collectionService.startManual(principal, request.source());
        return ApiResponse.success(new Accepted(true));
    }

    public record CollectRequest(@NotBlank String source) {}

    public record Accepted(boolean accepted) {}
}