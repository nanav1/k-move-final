package com.jpoparchive.back.review.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.ReviewRequest;
import com.jpoparchive.back.review.dto.ReviewResponse;
import com.jpoparchive.back.review.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation
        .AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;


    // 후기 등록
    @PostMapping
    public ApiResponse<ReviewResponse> create(

            @AuthenticationPrincipal MemberPrincipal principal,

            @Valid @RequestBody ReviewRequest request

    ) {

        return ApiResponse.success(
                reviewService.create(principal, request)
        );
    }


    // 후기 상세 조회
    @GetMapping("/{reviewId}")
    public ApiResponse<ReviewResponse> getDetail(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable Integer reviewId

    ) {

        return ApiResponse.success(
                reviewService.getDetail(
                        principal, reviewId)
        );
    }


    // 후기 수정
    @PatchMapping("/{reviewId}")
    public ApiResponse<ReviewResponse> update(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable Integer reviewId,

            @Valid @RequestBody ReviewRequest request

    ) {

        return ApiResponse.success(
                reviewService.update(
                        principal,
                        reviewId,
                        request)
        );
    }


    // 후기 삭제
    @DeleteMapping("/{reviewId}")
    public ApiResponse<Void> delete(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable Integer reviewId

    ) {

        reviewService.delete(principal, reviewId);

        return ApiResponse.success(null);
    }
}