package com.jpoparchive.back.member.entity;

import com.jpoparchive.back.music.entity.Artist;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;

import java.time.LocalDateTime;

@Entity
@Table(name = "favorites")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Favorite {

    // 복합 기본키
    @EmbeddedId
    private FavoriteId id;

    // 회원과 연결
    @MapsId("memberId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    // 아티스트와 연결
    @MapsId("artistId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artist_id", nullable = false)
    private Artist artist;

    // 알림 수신 여부
    @Column(name = "notify_enabled", nullable = false)
    private boolean notificationEnabled = true;

    // 등록 일시
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // 즐겨찾기 생성
    public Favorite(Member member, Artist artist) {

        this.member = member;
        this.artist = artist;

        this.id = new FavoriteId(
                member.getId(),
                artist.getArtistId()
        );

        this.notificationEnabled = true;
        this.createdAt = LocalDateTime.now();
    }

    // 알림 설정 변경
    public void changeNotification(boolean enabled) {
        this.notificationEnabled = enabled;
    }
}