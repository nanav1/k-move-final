package com.jpoparchive.back.music.dto.album;

public record AlbumSummary(
        String albumId,
        String title,
        String releaseDate,
        String type,
        String imageUrl
) {}