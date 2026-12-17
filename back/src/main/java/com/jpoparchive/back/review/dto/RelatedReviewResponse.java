package com.jpoparchive.back.review.dto;

import com.jpoparchive.back.review.entity.ReviewType;

import java.time.LocalDateTime;
import java.util.List;

// 관련 기록 목록 응답
public record RelatedReviewResponse(

        Integer reviewId,

        ReviewType type,

        String blockId,

        String title,

        String content,

        String nickname,

        String profileImageUrl,

        boolean isPublic,

        boolean isMine,

        LocalDateTime createdAt,

        String sessionDate,

        Integer sessionNumber,

        List<String> imageUrls,

        Long likeCount,

        Long commentCount,

        // 연계 앨범 정보
        String albumId,

        String albumTitle,

        // 연계 공연 정보
        Integer concertId,

        String concertTitle

) {

    // 전체 관련 기록 목록
    public record ListResponse(

            List<RelatedReviewResponse> items,

            boolean partial

    ) {}
}