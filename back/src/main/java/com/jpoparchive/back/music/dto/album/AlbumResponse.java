package com.jpoparchive.back.music.dto.album;

public record AlbumResponse(
        String albumId,
        String title,
        String releaseDate,
        String type,
        String imageUrl,
        String artistId,
        String artistName,
        String releaseId,
        int trackCount
) {}