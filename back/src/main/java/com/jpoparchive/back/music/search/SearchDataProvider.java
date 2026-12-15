package com.jpoparchive.back.music.search;

import org.springframework.core.io.ClassPathResource;

import java.util.List;

public class SearchDataProvider {
    private List<ArtistData> artists;

    ClassPathResource artistResource =
            new ClassPathResource("search/artist_search.json");
}