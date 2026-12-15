package com.jpoparchive.back.review.dto;

import com.jpoparchive.back.review.entity.Comment;
import com.jpoparchive.back.review.entity.ReviewType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record CommunityResponse() {

    // 댓글 등록 및 수정 요청
    public record CommentRequest(

            @NotBlank
            @Size(max = 500)
            String content

    ) {}


    // 댓글 응답
    public record CommentItem(

            Integer commentId,

            Long memberId,

            String nickname,

            String profileImageUrl,

            String content,

            boolean isMine,

            boolean canDelete,

            LocalDateTime createdAt,

            LocalDateTime updatedAt

    ) {

        public static CommentItem from(

                Comment comment,

                boolean isMine,

                boolean canDelete

        ) {

            return new CommentItem(

                    comment.getCommentId(),

                    comment.getMember().getId(),

                    comment.getMember().getNickname(),

                    comment.getMember()
                            .getProfileImageUrl(),

                    comment.getContent(),

                    isMine,

                    canDelete,

                    comment.getCreatedAt(),

                    comment.getUpdatedAt()
            );
        }
    }


    // 좋아요 상태
    public record LikeStatus(

            long likeCount,

            boolean isLiked

    ) {}


    // 댓글·좋아요 통합 정보
    public record Engagement(

            List<CommentItem> comments,

            long commentCount,

            long likeCount,

            boolean isLiked

    ) {}


    // 공개 기록 목록의 게시글 정보
    public record PublicItem(

            Integer reviewId,

            ReviewType type,

            String title,

            String content,

            String nickname,

            String profileImageUrl,

            boolean isPublic,

            LocalDateTime createdAt,

            long likeCount,

            long commentCount

    ) {}


    // 공개 기록 목록
    public record PublicRecords(

            List<PublicItem> items,

            int page,

            int size,

            boolean hasMore

    ) {}
}