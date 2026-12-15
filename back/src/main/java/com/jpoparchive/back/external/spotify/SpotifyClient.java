package com.jpoparchive.back.external.spotify;

import com.jpoparchive.back.external.common.http.ExternalRequestExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;

@Component
public class SpotifyClient {

    private final ExternalRequestExecutor requestExecutor;

    public SpotifyClient(ExternalRequestExecutor requestExecutor) {
        this.requestExecutor = requestExecutor;
    }

    private final RestClient client = RestClient.builder()
            .baseUrl("https://open.spotify.com")
            .build();

    public SpotifyOEmbedResponse getImage(String spotifyUrl) {
        return requestExecutor.get(client, SpotifyOEmbedResponse.class,
                "/oembed?url={url}", spotifyUrl);
    }
}
