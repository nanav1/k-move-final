package com.jpoparchive.back.concert.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SetlistResponse(
        int itemsPerPage,
        int page,
        int total,
        List<Setlist> setlist
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Setlist(
            String id,
            String versionId,
            String eventDate,
            String lastUpdated,
            Artist artist,
            Venue venue,
            Tour tour,
            Sets sets,
            String info,
            String url
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Artist(
            String mbid,
            String name
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Venue(
            String id,
            String name,
            City city
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record City(
            String name,
            Country country
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Country(
            String code,
            String name
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Tour(
            String name
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sets(
            List<ConcertSet> set
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ConcertSet(
            String name,
            Integer encore,
            List<Song> song
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Song(
            String name,
            String info,
            Artist cover,
            Artist with,
            Boolean tape
    ) {}
}