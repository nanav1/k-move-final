package com.jpoparchive.back.external.musicbrainz.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** External MusicBrainz lookup responses. */
public final class MbDetailResponses {
    private MbDetailResponses() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Artist(String id, String name, String country,
            @JsonProperty("life-span") LifeSpan lifeSpan,
            List<Alias> aliases, List<Relation> relations,
            @JsonProperty("release-groups") List<ReleaseGroup> releaseGroups) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LifeSpan(String begin) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Alias(String name) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Relation(Url url) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Url(String resource) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseGroup(String id, String title,
            @JsonProperty("first-release-date") String firstReleaseDate,
            @JsonProperty("primary-type") String primaryType,
            @JsonProperty("artist-credit") List<MbSearchResponses.ArtistCredit> artistCredits,
            List<Release> releases) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Release(String id,
            @JsonProperty("release-group") ReleaseGroup releaseGroup,
            List<Medium> media) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Medium(Integer position, List<Track> tracks) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Track(String id, String number, Integer position, String title,
            Long length, Recording recording) {}
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recording(String id, String title, Long length,
            @JsonProperty("first-release-date") String firstReleaseDate,
            @JsonProperty("artist-credit") List<MbSearchResponses.ArtistCredit> artistCredits,
            List<Relation> relations, List<Release> releases) {}
}
