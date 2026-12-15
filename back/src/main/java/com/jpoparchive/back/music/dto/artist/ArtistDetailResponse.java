package com.jpoparchive.back.music.dto.artist;

import com.jpoparchive.back.music.dto.album.AlbumSummary;

import java.util.List;

public record ArtistDetailResponse(
        ArtistResponse artist,
        List<AlbumSummary> recentAlbums
) {}