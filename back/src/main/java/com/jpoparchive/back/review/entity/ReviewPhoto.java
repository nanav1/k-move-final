package com.jpoparchive.back.review.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "review_photos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewPhoto {

    // 사진 고유 번호
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "photo_id")
    private Integer photoId;

    // 사진이 첨부된 후기
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Review review;

    // R2 파일 식별자
    @Column(name = "object_key",
            nullable = false, length = 1024)
    private String objectKey;

    // 첨부 사진 생성
    public ReviewPhoto(
            Review review,
            String objectKey
    ) {
        this.review = review;
        this.objectKey = objectKey;
    }
}