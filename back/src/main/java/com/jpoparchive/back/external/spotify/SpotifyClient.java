package com.jpoparchive.back.external.spotify;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;

@Component
public class SpotifyClient {
    private final RestClient client = RestClient.builder()
            .baseUrl("https://open.spotify.com")
            .build();

    public SpotifyOEmbedResponse getImage(String spotifyUrl) {
        return client.get()
                .uri("/oembed?url={url}", spotifyUrl)
                .retrieve()
                .body(SpotifyOEmbedResponse.class);
    }
}
