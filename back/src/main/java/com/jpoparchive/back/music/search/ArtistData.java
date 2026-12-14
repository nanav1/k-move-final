package com.jpoparchive.back.music.search;

import java.util.List;

public record ArtistData(
        String artist_primary,
        List<String> search_terms
) {
}
