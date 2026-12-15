package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

// 앨범 정보
@Entity
@Table(name = "albums")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Album {

    // 앨범 고유 식별자 (Release Group MBID)
    @Id
    @Column(name = "album_id", columnDefinition = "CHAR(36)")
    private String albumId;

    // 앨범 이름
    @Column(nullable = false, length = 255)
    private String name;

    // 최초 발매일
    @Column(name = "first_release_date", length = 10)
    private String firstReleaseDate;

    // 앨범 유형
    @Column(name = "album_type", length = 30)
    private String albumType;

    // 앨범 커버 이미지 주소
    @Column(name = "image_url", columnDefinition = "TEXT")
    private String imageUrl;

    // 대표 발매판 MBID
    @Column(name = "representative_release_id", length = 36)
    private String representativeReleaseId;


    // 참여 아티스트 목록
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "artist_credits",
            columnDefinition = "JSON",
            nullable = false
    )
    private List<ArtistCredit> artistCredits;

    // 마지막 앨범 정보 갱신 시각
    @Column(name = "synced_at")
    private LocalDateTime syncedAt;

    public Album(String albumId) {
        this.albumId = albumId;
    }

    // 앨범 정보 갱신
    public void updateInfo(
            String name,
            String firstReleaseDate,
            String albumType,
            String imageUrl,
            List<ArtistCredit> artistCredits
    ) {
        this.name = name;
        this.firstReleaseDate = firstReleaseDate;
        this.albumType = albumType;
        this.imageUrl = imageUrl;
        this.artistCredits = artistCredits;
        this.syncedAt = LocalDateTime.now();
    }

    // 대표 발매판 지정
    public void updateRepresentativeRelease(String releaseId) {
        this.representativeReleaseId = releaseId;
    }

}