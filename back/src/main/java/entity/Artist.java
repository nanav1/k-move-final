package com.jpoparchive.back.music.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "artists")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Artist {

    // 아티스트 고유 식별자
    @Id
    @Column(name = "artist_id",
            columnDefinition = "CHAR(36)")
    private String artistId;

    // 아티스트 이름
    @Column(nullable = false, length = 255)
    private String name;

    // 아티스트 이미지 주소
    @Column(name = "image_url",
            columnDefinition = "TEXT")
    private String imageUrl;

    public Artist(
            String artistId,
            String name,
            String imageUrl
    ) {
        this.artistId = artistId;
        this.name = name;
        this.imageUrl = imageUrl;
    }
}