package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

// 앨범 개별 발매판 정보
@Entity
@Table(name = "album_releases")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlbumRelease {

    // 발매판 고유 식별자 (Release MBID)
    @Id
    @Column(name = "release_id", columnDefinition = "CHAR(36)")
    private String releaseId;

    // 소속 앨범
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "album_id", nullable = false)
    private Album album;

    // 발매일
    @Column(name = "release_date", length = 10)
    private String releaseDate;

    // 발매 국가 코드
    @Column(name = "release_country", columnDefinition = "CHAR(2)")
    private String releaseCountry;

    // 디스크 구성 정보
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "media_info", columnDefinition = "JSON")
    private List<MediaInfo> mediaInfo;

    // 마지막 발매판 및 수록곡 갱신 시각
    @Column(name = "synced_at")
    private LocalDateTime syncedAt;

    public AlbumRelease(String releaseId, Album album) {
        this.releaseId = releaseId;
        this.album = album;
    }

    // 발매판 정보 갱신
    public void updateInfo(
            String releaseDate,
            String releaseCountry,
            List<MediaInfo> mediaInfo
    ) {
        this.releaseDate = releaseDate;
        this.releaseCountry = releaseCountry;
        this.mediaInfo = mediaInfo;
    }

    // 발매판 및 수록곡 갱신 완료
    public void markSynced() {
        this.syncedAt = LocalDateTime.now();
    }
}