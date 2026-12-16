package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

// 곡 정보
@Entity
@Table(name = "songs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Song {

    // 곡 고유 식별자 (Recording MBID)
    @Id
    @Column(name = "song_id", columnDefinition = "CHAR(36)")
    private String songId;

    // 곡 이름
    @Column(nullable = false, length = 255)
    private String name;

    // 한국어 표기명
    @Column(name = "korean_name", length = 255)
    private String koreanName;

    // 곡 재생 시간 (밀리초)
    @Column(name = "duration_ms")
    private Integer durationMs;

    // 최초 발매일
    @Column(name = "first_release_date", length = 10)
    private String firstReleaseDate;

    // 곡 이미지 주소
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    // 이미지 제공 서비스의 원본 주소
    @Column(name = "image_source_url", columnDefinition = "TEXT")
    private String imageSourceUrl;

    // 참여 아티스트 목록
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "artist_credits",
            columnDefinition = "JSON",
            nullable = false
    )
    private List<ArtistCredit> artistCredits;

    // 마지막 곡 정보 갱신 시각
    @Column(name = "synced_at")
    private LocalDateTime syncedAt;

    public Song(String songId) {
        this.songId = songId;
    }

    // 곡 정보 갱신
    public void updateInfo(
            String name,
            Integer durationMs,
            String firstReleaseDate,
            String imageUrl,
            String imageSourceUrl,
            List<ArtistCredit> artistCredits
    ) {
        this.name = name;
        this.durationMs = durationMs;
        this.firstReleaseDate = firstReleaseDate;
        this.imageUrl = imageUrl;
        this.imageSourceUrl = imageSourceUrl;
        this.artistCredits = artistCredits;
        this.syncedAt = LocalDateTime.now();
    }

    // 수록곡에서 기본 정보 뽑아서 저장
    public void initializeBasicInfo(
            String name,
            Integer durationMs,
            List<ArtistCredit> artistCredits
    ) {
        this.name = name;
        this.durationMs = durationMs;
        this.artistCredits = artistCredits;
    }
}