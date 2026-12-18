package com.jpoparchive.back.concert.client;

import com.jpoparchive.back.concert.dto.SetlistResponse;
import com.jpoparchive.back.external.common.cache.CacheType;
import com.jpoparchive.back.external.common.cache.ExternalCacheKey;
import com.jpoparchive.back.external.common.cache.ExternalCacheManager;
import com.jpoparchive.back.external.common.http.ExternalRequestExecutor;
import com.jpoparchive.back.external.common.http.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import java.util.List;

@Component
public class SetlistClient {

    private final RestClient restClient;
    private final ExternalCacheManager cacheManager;
    private final ExternalRequestExecutor requestExecutor;
    private final RateLimiter rateLimiter;

    public SetlistClient(
            @Value("${setlist.api.base-url}") String baseUrl,
            @Value("${setlist.api.key}") String apiKey,
            @Value("${setlist.api.request-interval-ms:550}")
            long requestIntervalMs,
            ExternalCacheManager cacheManager,
            ExternalRequestExecutor requestExecutor
    ) {
        this.cacheManager = cacheManager;
        this.requestExecutor = requestExecutor;
        this.rateLimiter = new RateLimiter(requestIntervalMs);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(
                        ExternalRequestExecutor.requestFactory()
                )
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("Accept", "application/json")
                .build();
    }

    // 아티스트별 공연 목록 조회
    public SetlistResponse getArtistSetlists(
            String mbid,
            int page
    ) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("artist-setlists", mbid + ":" + page),
                SetlistResponse.class,
                () -> {
                    try {
                        return request(
                                SetlistResponse.class,
                                "/artist/{mbid}/setlists?p={page}",
                                mbid, page
                        );

                    } catch (BusinessException e) {

                        if (e.getErrorCode() == ErrorCode.NOT_FOUND) {
                            return new SetlistResponse(
                                    20,
                                    page,
                                    0,
                                    List.of()
                            );
                        }

                        throw e;
                    }
                }
        );
    }

    // 국가 및 연도별 공연 검색
    public SetlistResponse searchSetlists(
            String mbid,
            String countryCode,
            Integer year,
            int page
    ) {
        String country = countryCode == null
                ? "" : countryCode.strip();

        String searchYear = year == null
                ? "" : year.toString();

        String identifier = mbid + ":"
                + country + ":"
                + searchYear + ":"
                + page;

        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("setlist-search", identifier),
                SetlistResponse.class,
                () -> {

                    String uri = "/search/setlists"
                            + "?artistMbid={mbid}&p={page}";

                    try {

                        if (!country.isBlank() && year != null) {
                            return request(
                                    SetlistResponse.class,
                                    uri + "&countryCode={country}&year={year}",
                                    mbid, page, country, year
                            );
                        }

                        if (!country.isBlank()) {
                            return request(
                                    SetlistResponse.class,
                                    uri + "&countryCode={country}",
                                    mbid, page, country
                            );
                        }

                        if (year != null) {
                            return request(
                                    SetlistResponse.class,
                                    uri + "&year={year}",
                                    mbid, page, year
                            );
                        }

                        return request(
                                SetlistResponse.class,
                                uri,
                                mbid, page
                        );

                    } catch (BusinessException e) {

                        // 검색 결과가 없는 경우 빈 목록 반환
                        if (e.getErrorCode() == ErrorCode.NOT_FOUND) {

                            return new SetlistResponse(
                                    20,
                                    page,
                                    0,
                                    List.of()
                            );
                        }

                        throw e;
                    }
                }
        );
    }

    // 개별 공연 상세 조회
    public SetlistResponse.Setlist getSetlist(
            String setlistId
    ) {
        return cacheManager.get(
                CacheType.SHORT,
                cacheKey("setlist-detail", setlistId),
                SetlistResponse.Setlist.class,
                () -> request(
                        SetlistResponse.Setlist.class,
                        "/setlist/{setlistId}",
                        setlistId
                )
        );
    }

    // 외부 API 캐시 키 생성
    private ExternalCacheKey cacheKey(
            String type,
            String identifier
    ) {
        return new ExternalCacheKey(
                "setlistfm",
                type,
                identifier
        );
    }

    // 공통 외부 API 요청 처리
    private <T> T request(
            Class<T> responseType,
            String uri,
            Object... variables
    ) {
        return requestExecutor.getWithRetry(
                "setlist.fm",
                restClient,
                responseType,
                rateLimiter,
                uri,
                variables
        );
    }
}