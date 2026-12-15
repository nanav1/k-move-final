package com.jpoparchive.back.music.dto.search;

public record ArtistSearchItem(
        String artistId,
        String name,
        String imageUrl,
        boolean isFavorite
) {}