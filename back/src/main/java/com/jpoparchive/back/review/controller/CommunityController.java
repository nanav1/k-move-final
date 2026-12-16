package com.jpoparchive.back.review.controller;

import com.jpoparchive.back.common.response.ApiResponse;

import com.jpoparchive.back.member.security.MemberPrincipal;

import com.jpoparchive.back.review.dto.CommunityResponse;
import com.jpoparchive.back.review.service.CommunityService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation
        .AuthenticationPrincipal;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class CommunityController {

    private final CommunityService communityService;


    // 1. 공개 기록 목록 조회
    @GetMapping("/public")
    public ApiResponse<CommunityResponse.PublicRecords>
    getPublicRecords(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size
    ) {

        return ApiResponse.success(

                communityService.getPublicRecords(

                        principal,

                        page,

                        size
                )
        );
    }


    // 2. 댓글 목록 조회
    @GetMapping("/{reviewId}/comments")
    public ApiResponse<List<CommunityResponse.CommentItem>>
    getComments(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId
    ) {

        return ApiResponse.success(

                communityService.getComments(

                        principal,

                        reviewId
                )
        );
    }


    // 3. 댓글 등록
    @PostMapping("/{reviewId}/comments")
    public ApiResponse<CommunityResponse.CommentItem>
    createComment(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId,

            @Valid @RequestBody
            CommunityResponse.CommentRequest request
    ) {

        return ApiResponse.success(

                communityService.createComment(

                        principal,

                        reviewId,

                        request
                )
        );
    }


    // 4. 댓글 수정
    @PatchMapping("/{reviewId}/comments/{commentId}")
    public ApiResponse<CommunityResponse.CommentItem>
    updateComment(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId,

            @PathVariable Integer commentId,

            @Valid @RequestBody
            CommunityResponse.CommentRequest request
    ) {

        return ApiResponse.success(

                communityService.updateComment(

                        principal,

                        reviewId,

                        commentId,

                        request
                )
        );
    }


    // 5. 댓글 삭제
    @DeleteMapping("/{reviewId}/comments/{commentId}")
    public ApiResponse<Void> deleteComment(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId,

            @PathVariable Integer commentId
    ) {

        communityService.deleteComment(

                principal,

                reviewId,

                commentId
        );

        return ApiResponse.success(null);
    }


    // 6. 좋아요 상태 조회
    @GetMapping("/{reviewId}/likes")
    public ApiResponse<CommunityResponse.LikeStatus>
    getLikeStatus(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId
    ) {

        return ApiResponse.success(

                communityService.getLikeStatus(

                        principal,

                        reviewId
                )
        );
    }


    // 7. 좋아요 등록
    @PostMapping("/{reviewId}/likes")
    public ApiResponse<CommunityResponse.LikeStatus>
    addLike(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId
    ) {

        return ApiResponse.success(

                communityService.addLike(

                        principal,

                        reviewId
                )
        );
    }


    // 8. 좋아요 취소
    @DeleteMapping("/{reviewId}/likes")
    public ApiResponse<CommunityResponse.LikeStatus>
    removeLike(

            @AuthenticationPrincipal
            MemberPrincipal principal,

            @PathVariable Integer reviewId
    ) {

        return ApiResponse.success(

                communityService.removeLike(

                        principal,

                        reviewId
                )
        );
    }
}