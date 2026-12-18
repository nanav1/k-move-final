package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.Comment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import java.util.List;
import java.util.Optional;


public interface CommentRepository
        extends JpaRepository<Comment, Integer> {

    // 특정 게시글의 댓글을 오래된 순서로 조회
    @EntityGraph(attributePaths = "member")
    List<Comment>
    findAllByReview_ReviewIdOrderByCreatedAtAscCommentIdAsc(
            Integer reviewId
    );

    // 특정 게시글의 특정 댓글 조회
    Optional<Comment>
    findByCommentIdAndReview_ReviewId(
            Integer commentId,
            Integer reviewId
    );

    // 댓글 개수
    long countByReview_ReviewId(
            Integer reviewId
    );

    @EntityGraph(attributePaths = "member")
    Slice<Comment> findByReview_ReviewIdAndReview_PublicVisibleTrue(
            Integer reviewId, Pageable pageable
    );
}