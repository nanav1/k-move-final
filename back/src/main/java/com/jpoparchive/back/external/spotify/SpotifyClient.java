package com.jpoparchive.back.external.spotify;

import com.jpoparchive.back.external.common.cache.CacheType;
import com.jpoparchive.back.external.common.cache.ExternalCacheKey;
import com.jpoparchive.back.external.common.cache.ExternalCacheManager;
import com.jpoparchive.back.external.common.http.ExternalRequestExecutor;
import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class SpotifyClient {

    private final ExternalRequestExecutor requestExecutor;
    private final ExternalCacheManager cacheManager;

    private final RestClient client = RestClient.builder()
            .baseUrl("https://open.spotify.com")
            .requestFactory(ExternalRequestExecutor.requestFactory())
            .build();

    // Spotify 이미지 조회
    public SpotifyOEmbedResponse getImage(String url) {
        return cacheManager.get(
                CacheType.LONG,
                new ExternalCacheKey("spotify", "image", url),
                SpotifyOEmbedResponse.class,
                () -> requestImage(url),
                result -> result.thumbnailUrl() != null
                        && !result.thumbnailUrl().isBlank()
        );
    }

    // Spotify oEmbed API 호출
    private SpotifyOEmbedResponse requestImage(String url) {
        return requestExecutor.get(
                "Spotify",
                client,
                SpotifyOEmbedResponse.class,
                "/oembed?url={url}",
                url
        );
    }
}