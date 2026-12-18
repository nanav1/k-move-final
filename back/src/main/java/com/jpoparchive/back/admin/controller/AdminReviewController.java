package com.jpoparchive.back.admin.controller;

import com.jpoparchive.back.admin.service.AdminReviewService;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.member.security.MemberPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reviews")
@RequiredArgsConstructor
public class AdminReviewController {

    private final AdminReviewService service;

    @GetMapping
    public ApiResponse<AdminReviewService.Result<AdminReviewService.ReviewItem>> getReviews(
            @AuthenticationPrincipal MemberPrincipal principal,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(service.getReviews(principal, keyword, page, limit));
    }

    @GetMapping("/{reviewId:[0-9]+}/comments")
    public ApiResponse<AdminReviewService.Result<AdminReviewService.CommentItem>> getComments(
            @AuthenticationPrincipal MemberPrincipal principal,
            @PathVariable Integer reviewId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.success(service.getComments(principal, reviewId, page, limit));
    }

    @DeleteMapping("/{reviewId:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(
            @AuthenticationPrincipal MemberPrincipal principal,
            @PathVariable Integer reviewId
    ) {
        service.deleteReview(principal, reviewId);
    }

    @DeleteMapping("/{reviewId:[0-9]+}/comments/{commentId:[0-9]+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @AuthenticationPrincipal MemberPrincipal principal,
            @PathVariable Integer reviewId,
            @PathVariable Integer commentId
    ) {
        service.deleteComment(principal, reviewId, commentId);
    }
}