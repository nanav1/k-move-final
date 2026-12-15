package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.ReviewLike;
import com.jpoparchive.back.review.entity.ReviewLikeId;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewLikeRepository
        extends JpaRepository<ReviewLike, ReviewLikeId> {

    // 특정 게시글의 좋아요 개수 조회
    long countById_ReviewId(
            Integer reviewId
    );
}