package com.jpoparchive.back.music.dto.search;

public record AlbumSearchItem(
        String albumId,
        String title,
        String releaseDate,
        String artistId,
        String artistName,
        String imageUrl
) {}