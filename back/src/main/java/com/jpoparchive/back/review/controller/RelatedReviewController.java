package com.jpoparchive.back.review.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.RelatedReviewResponse;
import com.jpoparchive.back.review.service.RelatedReviewService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation
        .AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RelatedReviewController {

    private final RelatedReviewService relatedReviewService;


    // 공연별 관련 후기 조회
    @GetMapping("/concerts/{concertId}/reviews")
    public ApiResponse<RelatedReviewResponse.ListResponse>
    getConcertReviews(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable Integer concertId,

            @RequestParam(required = false) String scope
    ) {

        return ApiResponse.success(
                relatedReviewService.getConcertReviews(
                        principal,
                        concertId,
                        scope
                )
        );
    }


    // 앨범별 관련 감상 조회
    @GetMapping("/albums/{albumId}/reviews")
    public ApiResponse<RelatedReviewResponse.ListResponse>
    getAlbumReviews(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable String albumId,

            @RequestParam(required = false) String scope
    ) {

        return ApiResponse.success(
                relatedReviewService.getAlbumReviews(
                        principal,
                        albumId,
                        scope
                )
        );
    }


    // 곡별 관련 감상 통합 조회
    @GetMapping("/songs/{songId}/reviews")
    public ApiResponse<RelatedReviewResponse.ListResponse>
    getSongReviews(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable String songId,

            @RequestParam(required = false) String scope
    ) {

        return ApiResponse.success(
                relatedReviewService.getSongReviews(
                        principal,
                        songId,
                        scope
                )
        );
    }
}