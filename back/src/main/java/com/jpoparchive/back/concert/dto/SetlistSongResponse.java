package com.jpoparchive.back.concert.dto;

// 개별 곡 정보
public record SetlistSongResponse(

        Integer setlistTrackId,

        int position,
        String songId,
        String title,
        String info,
        Integer encore,
        boolean tape,
        String coverArtist

) {}