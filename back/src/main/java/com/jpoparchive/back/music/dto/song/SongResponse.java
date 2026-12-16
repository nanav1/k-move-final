package com.jpoparchive.back.music.dto.song;

public record SongResponse(
        String songId,
        String title,
        String artistId,
        String artistName,
        String releaseDate,
        Long durationMs,
        String imageUrl,
        String imageSourceUrl
) {}