package com.jpoparchive.back.music.entity;

// 앨범 및 곡의 참여 아티스트 정보
public record ArtistCredit(

        // 아티스트 고유 식별자
        String artistId,

        // 아티스트 이름
        String name

) {}