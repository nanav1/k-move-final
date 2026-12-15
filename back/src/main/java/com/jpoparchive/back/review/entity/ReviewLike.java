package com.jpoparchive.back.review.entity;

import com.jpoparchive.back.member.entity.Member;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(name = "review_likes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewLike {

    // 복합 기본키
    @EmbeddedId
    private ReviewLikeId id;

    // 좋아요 대상 게시글
    @MapsId("reviewId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Review review;

    // 좋아요를 누른 회원
    @MapsId("memberId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Member member;

    // 좋아요 등록 일시
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;


    // 좋아요 생성
    public ReviewLike(
            Review review,
            Member member
    ) {

        this.id = new ReviewLikeId(
                review.getReviewId(),
                member.getId()
        );

        this.review = review;
        this.member = member;
        this.createdAt = LocalDateTime.now();
    }
}