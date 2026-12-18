package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.Review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Collection;

import com.jpoparchive.back.review.entity.ReviewType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository
        extends JpaRepository<Review, Integer> {

    // 회원이 작성한 모든 기록 조회
    List<Review> findAllByMember_Id(Long memberId);

    // 후기 수정·삭제 시 동시 접근 방지
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findOneByReviewId(
            Integer reviewId
    );

    // 관련 후기 및 작성자 정보 조회
    @EntityGraph(attributePaths = "member")
    List<Review> findAllByReviewIdIn(
            Collection<Integer> reviewIds
    );

    List<Review> findTop3ByMember_IdAndReviewTypeOrderByCreatedAtDescReviewIdDesc(
            Long memberId,
            ReviewType reviewType
    );

    // 다른 사용자의 공개 기록을 최신순으로 조회
    @EntityGraph(attributePaths = "member")
    @Query("""
    SELECT r
    FROM Review r
    WHERE r.publicVisible = true
      AND r.member.id <> :viewerId
    ORDER BY r.createdAt DESC, r.reviewId DESC
    """)
    Slice<Review> findPublicRecords(

            @Param("viewerId") Long viewerId,

            Pageable pageable
    );
}