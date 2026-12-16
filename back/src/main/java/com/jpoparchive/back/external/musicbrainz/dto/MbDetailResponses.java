package com.jpoparchive.back.external.musicbrainz.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// MusicBrainz 상세 조회 응답 DTO
public final class MbDetailResponses {

    private MbDetailResponses() {
    }

    // 아티스트 기본 정보
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Artist(
            String id,
            String name,
            String country,
            String type,
            String disambiguation,
            @JsonProperty("life-span") LifeSpan lifeSpan,
            List<Alias> aliases,
            List<Relation> relations
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LifeSpan(String begin) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Alias(String name) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Relation(Url url) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Url(String resource) {}

    // 앨범 상세 정보
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseGroup(
            String id,
            String title,
            @JsonProperty("first-release-date") String firstReleaseDate,
            @JsonProperty("primary-type") String primaryType,
            @JsonProperty("artist-credit")
            List<MbSearchResponses.ArtistCredit> artistCredits,
            List<Release> releases
    ) {}

    // 아티스트 음반 목록
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ReleaseGroupList(
            @JsonProperty("release-group-count") int count,
            @JsonProperty("release-group-offset") int offset,
            @JsonProperty("release-groups")
            List<ReleaseGroup> releaseGroups
    ) {}

    // 발매판 정보
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Release(
            String id,
            String status,
            String country,
            String date,
            @JsonProperty("release-group") ReleaseGroup releaseGroup,
            List<Medium> media
    ) {}

    // 디스크 정보
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Medium(
            Integer position,
            String format,
            @JsonProperty("track-count") Integer trackCount,
            List<Track> tracks
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Track(
            String id,
            String number,
            Integer position,
            String title,
            Long length,
            Recording recording
    ) {}

    // 곡 상세 정보
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Recording(
            String id,
            String title,
            Long length,
            @JsonProperty("first-release-date") String firstReleaseDate,
            @JsonProperty("artist-credit")
            List<MbSearchResponses.ArtistCredit> artistCredits,
            List<Relation> relations,
            List<Release> releases
    ) {}
}