package com.jpoparchive.back.external.musicbrainz;

import com.jpoparchive.back.external.common.cache.CacheType;
import com.jpoparchive.back.external.common.cache.ExternalCacheKey;
import com.jpoparchive.back.external.common.cache.ExternalCacheManager;
import com.jpoparchive.back.external.common.http.ExternalRequestExecutor;
import com.jpoparchive.back.external.common.http.RateLimiter;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class MusicBrainzClient {

    private static final long REQUEST_INTERVAL_MS = 1100L;

    private final ExternalRequestExecutor requestExecutor;
    private final ExternalCacheManager cacheManager;
    private final RateLimiter rateLimiter = new RateLimiter(REQUEST_INTERVAL_MS);

    private final RestClient client = RestClient.builder()
            .baseUrl("https://musicbrainz.org/ws/2")
            .requestFactory(ExternalRequestExecutor.requestFactory())
            .defaultHeader("User-Agent", "JPOPArchive/0.1 (contact: lee9883t@gmail.com)")
            .build();

    // 아티스트 검색
    public MbSearchResponses.ArtistSearch searchArtists(String query) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("artist-search", query),
                MbSearchResponses.ArtistSearch.class,
                () -> request(MbSearchResponses.ArtistSearch.class,
                        "/artist?query={query}&fmt=json", query),
                result -> result.artists() != null && !result.artists().isEmpty()
        );
    }

    // 앨범 검색
    public MbSearchResponses.ReleaseGroupSearch searchReleaseGroups(String query) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("release-group-search", query),
                MbSearchResponses.ReleaseGroupSearch.class,
                () -> request(MbSearchResponses.ReleaseGroupSearch.class,
                        "/release-group?query={query}&fmt=json", query),
                result -> result.releaseGroups() != null && !result.releaseGroups().isEmpty()
        );
    }

    // 곡 검색
    public MbSearchResponses.RecordingSearch searchRecordings(String query) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("recording-search", query),
                MbSearchResponses.RecordingSearch.class,
                () -> request(MbSearchResponses.RecordingSearch.class,
                        "/recording?query={query}&fmt=json", query),
                result -> result.recordings() != null && !result.recordings().isEmpty()
        );
    }

    // 아티스트 기본 정보 조회
    public MbDetailResponses.Artist getArtist(String mbid) {
        return cacheManager.get(
                CacheType.LONG,
                cacheKey("artist-info", mbid),
                MbDetailResponses.Artist.class,
                () -> request(MbDetailResponses.Artist.class,
                        "/artist/{mbid}?inc={inc}&fmt=json",
                        mbid, "aliases+url-rels")
        );
    }

    // 아티스트 음반 목록 조회
    public MbDetailResponses.ReleaseGroupList getArtistReleaseGroups(
            String mbid, int limit, int offset) {

        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("artist-release-groups",
                        mbid + ":" + limit + ":" + offset),
                MbDetailResponses.ReleaseGroupList.class,
                () -> request(MbDetailResponses.ReleaseGroupList.class,
                        "/release-group?artist={mbid}&limit={limit}&offset={offset}&fmt=json",
                        mbid, limit, offset),
                result -> result.releaseGroups() != null
                        && !result.releaseGroups().isEmpty()
        );
    }

    // 앨범 상세 조회
    public MbDetailResponses.ReleaseGroup getReleaseGroup(String mbid) {
        return cacheManager.get(
                CacheType.LONG,
                cacheKey("release-group-detail", mbid),
                MbDetailResponses.ReleaseGroup.class,
                () -> request(MbDetailResponses.ReleaseGroup.class,
                        "/release-group/{mbid}?inc={inc}&fmt=json",
                        mbid, "artist-credits+releases+media")
        );
    }

    // 발매판 및 수록곡 조회
    public MbDetailResponses.Release getRelease(String mbid) {
        return cacheManager.get(
                CacheType.LONG,
                cacheKey("release-detail", mbid),
                MbDetailResponses.Release.class,
                () -> request(MbDetailResponses.Release.class,
                        "/release/{mbid}?inc={inc}&fmt=json",
                        mbid, "recordings+release-groups")
        );
    }

    // 곡 상세 조회
    public MbDetailResponses.Recording getRecording(String mbid) {
        return cacheManager.get(
                CacheType.LONG,
                cacheKey("recording-detail", mbid),
                MbDetailResponses.Recording.class,
                () -> request(MbDetailResponses.Recording.class,
                        "/recording/{mbid}?inc={inc}&fmt=json",
                        mbid, "artist-credits+releases+release-groups+url-rels")
        );
    }

    // 아티스트 음반 유형별 목록 조회
    public MbDetailResponses.ReleaseGroupList getArtistReleaseGroups(
            String mbid, String type, int limit, int offset) {

        // 전체 조회는 기존 캐시 재사용
        if ("all".equalsIgnoreCase(type)) {
            return getArtistReleaseGroups(mbid, limit, offset);
        }

        return cacheManager.get(
                CacheType.SHORT,
                cacheKey(
                        "artist-release-groups",
                        mbid + ":" + type + ":" + limit + ":" + offset
                ),
                MbDetailResponses.ReleaseGroupList.class,
                () -> request(
                        MbDetailResponses.ReleaseGroupList.class,
                        "/release-group?artist={mbid}&type={type}&limit={limit}&offset={offset}&fmt=json",
                        mbid, type, limit, offset
                ),
                result -> result.releaseGroups() != null
                        && !result.releaseGroups().isEmpty()
        );
    }

    private ExternalCacheKey cacheKey(String type, String identifier) {
        return new ExternalCacheKey("musicbrainz", type, identifier);
    }

    private <T> T request(Class<T> responseType, String uri, Object... variables) {
        return requestExecutor.getWithRetry(
                "MusicBrainz", client, responseType, rateLimiter, uri, variables
        );
    }

//    // 세트리스트 곡 매칭 전용 검색
//    public MbSearchResponses.RecordingSearch
//    searchRecordingsForMatching(String query) {
//
//        return cacheManager.get(
//
//                CacheType.SHORT,
//
//                cacheKey("recording-matching", query),
//
//                MbSearchResponses.RecordingSearch.class,
//
//                () -> request(
//                        MbSearchResponses.RecordingSearch.class,
//                        "/recording?query={query}&limit=100&fmt=json",
//                        query
//                ),
//
//                result -> result.recordings() != null
//                        && !result.recordings().isEmpty()
//        );
//    }

    public MbSearchResponses.RecordingSearch searchRecordingsForMatching(
            String query
    ) {
        return searchRecordingsForMatching(query, 0);
    }

    // 페이지별 곡 검색
    public MbSearchResponses.RecordingSearch searchRecordingsForMatching(
            String query,
            int offset
    ) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey(
                        "recording-matching",
                        query + ":offset=" + offset
                ),
                MbSearchResponses.RecordingSearch.class,
                () -> request(
                        MbSearchResponses.RecordingSearch.class,
                        "/recording?query={query}&limit=100&offset={offset}&fmt=json",
                        query,
                        offset
                ),
                result -> result.recordings() != null
                        && !result.recordings().isEmpty()
        );
    }
}