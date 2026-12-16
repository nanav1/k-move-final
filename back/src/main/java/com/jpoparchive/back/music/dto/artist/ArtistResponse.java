package com.jpoparchive.back.music.dto.artist;

import java.util.List;

public record ArtistResponse(
        String artistId,
        String name,
        String country,
        Integer startYear,
        String imageUrl,
        boolean isFavorite,
        List<String> aliases
) {}