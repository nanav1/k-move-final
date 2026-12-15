package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 앨범 발매판 수록곡 정보
@Entity
@Table(name = "album_tracks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AlbumTrack {

    // 트랙 고유 식별자 (Track MBID)
    @Id
    @Column(name = "track_id", columnDefinition = "CHAR(36)")
    private String trackId;

    // 소속 발매판
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "release_id", nullable = false)
    private AlbumRelease release;

    // 연결된 곡 (Recording MBID)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "song_id")
    private Song song;

    // 트랙 이름
    @Column(nullable = false, length = 255)
    private String title;

    // 디스크 번호
    @Column(name = "disc_no", nullable = false)
    private Integer discNo;

    // 디스크 내 트랙 순서
    @Column(name = "track_position", nullable = false)
    private Integer trackPosition;

    // 발매판에 표시되는 트랙 번호
    @Column(name = "track_number", nullable = false, length = 20)
    private String trackNumber;

    // 트랙 재생 시간 (밀리초)
    @Column(name = "duration_ms")
    private Integer durationMs;

    public AlbumTrack(
            String trackId,
            AlbumRelease release
    ) {
        this.trackId = trackId;
        this.release = release;
    }

    // 수록곡 정보 갱신
    public void updateInfo(
            Song song,
            String title,
            Integer discNo,
            Integer trackPosition,
            String trackNumber,
            Integer durationMs
    ) {
        this.song = song;
        this.title = title;
        this.discNo = discNo;
        this.trackPosition = trackPosition;
        this.trackNumber = trackNumber;
        this.durationMs = durationMs;
    }
}