package com.jpoparchive.back.member.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.dto.AddFavoriteRequest;
import com.jpoparchive.back.member.dto.FavoriteResponse;
import com.jpoparchive.back.member.dto.FavoriteNotificationRequest;
import com.jpoparchive.back.member.security.MemberPrincipal;
import com.jpoparchive.back.member.service.FavoriteService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;


    // 즐겨찾기 목록 조회
    @GetMapping
    public ApiResponse<List<FavoriteResponse>> getFavorites(
            @AuthenticationPrincipal MemberPrincipal principal
    ) {

        return ApiResponse.success(
                favoriteService.getFavorites(principal)
        );
    }


    // 즐겨찾기 등록
    @PostMapping
    public ApiResponse<FavoriteResponse> addFavorite(

            @AuthenticationPrincipal MemberPrincipal principal,

            @Valid @RequestBody AddFavoriteRequest request
    ) {

        return ApiResponse.success(
                favoriteService.addFavorite(principal, request)
        );
    }


    // 즐겨찾기 해제
    @DeleteMapping("/{artistId}")
    public ApiResponse<Void> removeFavorite(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable String artistId
    ) {

        favoriteService.removeFavorite(principal, artistId);

        return ApiResponse.success(null);
    }


    // 알림 수신 설정 변경
    @PatchMapping("/{artistId}/notification")
    public ApiResponse<Void> updateNotification(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable String artistId,

            @Valid @RequestBody FavoriteNotificationRequest request
    ) {

        favoriteService.updateNotification(
                principal,
                artistId,
                request
        );

        return ApiResponse.success(null);
    }
}