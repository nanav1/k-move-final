package com.jpoparchive.back.external.spotify;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class SpotifyClient {
    private final RestClient client = RestClient.builder()
            .baseUrl("https://open.spotify.com")
            .build();

    public Map<?,?> getImage(String spotifyUrl) {
        return client.get()
                .uri("/oembed?url={url}", spotifyUrl)
                .retrieve()
                .body(Map.class);
    }
}
