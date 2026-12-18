package com.jpoparchive.back.external.musicbrainz.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// MusicBrainz 검색 응답 DTO
public final class MbSearchResponses {

    private MbSearchResponses() {
    }

    // 아티스트 검색 결과
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArtistSearch(
            Integer count,
            Integer offset,
            List<Artist> artists
    ) {}

    // 앨범 검색 결과
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseGroupSearch(
            Integer count,
            Integer offset,
            @JsonProperty("release-groups") List<ReleaseGroup> releaseGroups
    ) {}

    // 곡 검색 결과
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecordingSearch(
            Integer count,
            Integer offset,
            List<Recording> recordings
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Artist(
            String id,
            String name,
            List<Alias> aliases
    ) {

        // 기존 생성자 호환
        public Artist(String id, String name) {
            this(id, name, List.of());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Alias(
            String name
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ArtistCredit(Artist artist) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseGroup(
            String id,
            String title,
            @JsonProperty("first-release-date") String firstReleaseDate,
            @JsonProperty("artist-credit") List<ArtistCredit> artistCredits
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recording(
            String id,
            String title,

            @JsonProperty("artist-credit")
            List<ArtistCredit> artistCredits,

            List<Alias> aliases,
            List<RecordingRelease> releases,

            String disambiguation,
            Boolean video,

            @JsonProperty("first-release-date")
            String firstReleaseDate
    ) {

        public Recording(
                String id,
                String title,
                List<ArtistCredit> artistCredits
        ) {
            this(
                    id, title, artistCredits,
                    List.of(), List.of(),
                    null, null, null
            );
        }

        public Recording(
                String id,
                String title,
                List<ArtistCredit> artistCredits,
                List<Alias> aliases,
                List<RecordingRelease> releases
        ) {
            this(
                    id, title, artistCredits,
                    aliases, releases,
                    null, null, null
            );
        }
    }


    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecordingRelease(
            String id,
            String title,
            String status,
            String date,

            @JsonProperty("release-group")
            RecordingReleaseGroup releaseGroup,

            List<RecordingMedium> media
    ) {}


    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecordingMedium(
            List<RecordingTrack> tracks
    ) {}


    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecordingTrack(
            String title
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RecordingReleaseGroup(

            @JsonProperty("primary-type")
            String primaryType,

            @JsonProperty("secondary-types")
            List<String> secondaryTypes

    ) {}
}