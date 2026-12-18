package com.jpoparchive.back.review.repository;

import com.jpoparchive.back.review.entity.Review;
import com.jpoparchive.back.review.entity.ReviewType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Integer> {

    // 회원이 작성한 모든 기록 조회
    List<Review> findAllByMember_Id(Long memberId);

    // 캘린더에 표시할 회차 중 회원이 후기를 작성한 회차 조회
    @Query("""
            SELECT DISTINCT sessionId
            FROM Review r
            JOIN r.sessionIds sessionId
            WHERE r.member.id = :memberId
              AND r.reviewType = com.jpoparchive.back.review.entity.ReviewType.CONCERT
              AND sessionId IN :sessionIds
            """)
    List<Integer> findReviewedSessionIds(
            @Param("memberId") Long memberId,
            @Param("sessionIds") Collection<Integer> sessionIds
    );

    // 후기 수정·삭제 시 동시 접근 방지
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findOneByReviewId(Integer reviewId);

    // 관련 후기 및 작성자 정보 조회
    @EntityGraph(attributePaths = "member")
    List<Review> findAllByReviewIdIn(Collection<Integer> reviewIds);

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

    @EntityGraph(attributePaths = "member")
    Slice<Review> findByPublicVisibleTrueAndTitleContainingIgnoreCase(
            String keyword, Pageable pageable
    );

    boolean existsByReviewIdAndPublicVisibleTrue(Integer reviewId);

    @Query("""
        SELECT r.member.id FROM Review r
        WHERE r.reviewId = :reviewId AND r.publicVisible = true
        """)
    Optional<Long> findPublicReviewOwnerId(@Param("reviewId") Integer reviewId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Review> findByReviewIdAndPublicVisibleTrue(Integer reviewId);
}