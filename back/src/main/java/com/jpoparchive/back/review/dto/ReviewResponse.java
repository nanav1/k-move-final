package com.jpoparchive.back.review.dto;

import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;

import com.jpoparchive.back.review.repository
        .ReviewTargetRepository.ConcertInfo;

import com.jpoparchive.back.review.repository
        .ReviewTargetRepository.AlbumInfo;

import com.jpoparchive.back.review.repository
        .ReviewTargetRepository.SongInfo;

import com.jpoparchive.back.review.repository
        .ReviewTargetRepository.SessionInfo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ReviewResponse(

        ReviewInfo review,

        ConcertInfo concert,

        AlbumInfo album,

        SongInfo song,

        List<SessionInfo> sessions,

        List<SessionInfo> allSessions,

        List<CommunityResponse.CommentItem> comments

) {

    public record ReviewInfo(

            Integer reviewId,

            ReviewType type,

            Long memberId,

            String nickname,

            String profileImageUrl,

            String title,

            Map<String, Object> content,

            boolean isPublic,

            boolean isMine,

            String releaseId,

            LocalDateTime createdAt,

            LocalDateTime updatedAt,

            long likeCount,

            long commentCount,

            boolean isLiked

    ) {

        public static ReviewInfo from(

                Review review,

                boolean isMine,

                CommunityResponse.Engagement engagement

        ) {

            return new ReviewInfo(

                    review.getReviewId(),

                    review.getReviewType(),

                    review.getMember().getId(),

                    review.getMember().getNickname(),

                    review.getMember()
                            .getProfileImageUrl(),

                    review.getTitle(),

                    review.getBodyJson(),

                    review.isPublicVisible(),

                    isMine,

                    review.getReleaseId(),

                    review.getCreatedAt(),

                    review.getUpdatedAt(),

                    engagement.likeCount(),

                    engagement.commentCount(),

                    engagement.isLiked()
            );
        }
    }
}