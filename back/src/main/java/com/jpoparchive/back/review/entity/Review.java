package com.jpoparchive.back.review.entity;

import com.jpoparchive.back.member.entity.Member;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashSet;

@Entity
@Table(name = "reviews")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    // 후기 고유 번호
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "review_id")
    private Integer reviewId;

    // 작성자
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    // 기록 유형
    @Enumerated(EnumType.STRING)
    @Column(name = "review_type",
            nullable = false, length = 10)
    private ReviewType reviewType;

    // 앨범 식별자
    @Column(name = "album_id",
            columnDefinition = "CHAR(36)")
    private String albumId;

    // 앨범 발매판 식별자
    @Column(name = "release_id",
            columnDefinition = "CHAR(36)")
    private String releaseId;

    // 곡 식별자
    @Column(name = "song_id",
            columnDefinition = "CHAR(36)")
    private String songId;

    // 제목
    @Column(nullable = false, length = 255)
    private String title;

    // Tiptap JSON 본문
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "body_json",
            nullable = false,
            columnDefinition = "JSON")
    private Map<String, Object> bodyJson;

    // 공개 여부
    @Column(name = "is_public", nullable = false)
    private boolean publicVisible;

    // 작성 일시
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 수정 일시
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // 관람한 공연 회차
    @ElementCollection
    @CollectionTable(
            name = "review_sessions",
            joinColumns = @JoinColumn(name = "review_id")
    )
    @Column(name = "session_id", nullable = false)
    private Set<Integer> sessionIds =
            new LinkedHashSet<>();


    // 후기 생성
    public Review(
            Member member,
            ReviewType reviewType,
            String albumId,
            String releaseId,
            String songId,
            String title,
            Map<String, Object> bodyJson,
            boolean publicVisible,
            Set<Integer> sessionIds
    ) {

        this.member = member;
        this.reviewType = reviewType;
        this.albumId = albumId;
        this.releaseId = releaseId;
        this.songId = songId;
        this.title = title;
        this.bodyJson = bodyJson;
        this.publicVisible = publicVisible;

        this.sessionIds.addAll(sessionIds);

        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }


    // 후기 수정
    public void update(
            String title,
            Map<String, Object> bodyJson,
            boolean publicVisible,
            String releaseId,
            Set<Integer> sessionIds
    ) {

        this.title = title;
        this.bodyJson = bodyJson;
        this.publicVisible = publicVisible;
        this.releaseId = releaseId;

        this.sessionIds.clear();
        this.sessionIds.addAll(sessionIds);

        this.updatedAt = LocalDateTime.now();
    }
}