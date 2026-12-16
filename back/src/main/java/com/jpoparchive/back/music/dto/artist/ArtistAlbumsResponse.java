package com.jpoparchive.back.music.dto.artist;

import com.jpoparchive.back.music.dto.album.AlbumSummary;

import java.util.List;

// 아티스트별 앨범 목록 응답
public record ArtistAlbumsResponse(
        String artistId,
        String artistName,
        String imageUrl,
        List<AlbumSummary> albums,
        boolean hasMore
) {}