package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

// 아티스트 정보
@Entity
@Table(name = "artists")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Artist {

    // 아티스트 고유 식별자
    @Id
    @Column(name = "artist_id", columnDefinition = "CHAR(36)")
    private String artistId;

    // 아티스트 이름
    @Column(nullable = false, length = 255)
    private String name;

    // 한국어 표기명
    @Column(name = "korean_name", length = 255)
    private String koreanName;

    // 아티스트 별칭 목록
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSON")
    private List<String> aliases;

    // 주요 활동 국가 코드
    @Column(columnDefinition = "CHAR(2)")
    private String country;

    // 활동 시작일
    @Column(name = "begin_date", length = 10)
    private String beginDate;

    // 아티스트 유형
    @Column(name = "artist_type", length = 20)
    private String artistType;

    // 동명이인 구분 정보
    @Column(length = 255)
    private String disambiguation;

    // 아티스트 이미지 주소
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    // 마지막 기본 정보 갱신 시각
    @Column(name = "synced_at")
    private LocalDateTime syncedAt;

    // 마지막 프로필 이미지 갱신 시각
    @Column(name = "image_synced_at")
    private LocalDateTime imageSyncedAt;

    public Artist(
            String artistId,
            String name,
            String imageUrl
    ) {
        this.artistId = artistId;
        this.name = name;
        this.imageUrl = imageUrl;
    }

    // 아티스트 기본 정보 갱신
    public void updateInfo(
            String name,
            List<String> aliases,
            String country,
            String beginDate,
            String artistType,
            String disambiguation
    ) {
        this.name = name;
        this.aliases = aliases;
        this.country = country;
        this.beginDate = beginDate;
        this.artistType = artistType;
        this.disambiguation = disambiguation;
        this.syncedAt = LocalDateTime.now();
    }

    // 프로필 이미지 갱신
    public void updateImage(String imageUrl) {
        this.imageUrl = imageUrl;
        this.imageSyncedAt = LocalDateTime.now();
    }
}