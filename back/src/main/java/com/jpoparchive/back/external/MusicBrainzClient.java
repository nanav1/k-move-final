package com.jpoparchive.back.external;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class MusicBrainzClient {

    private final RestClient client = RestClient.builder()
            .baseUrl("https://musicbrainz.org/ws/2")
            .build();

    public Map<?,?> search(String type, String query) {
        return client.get()
                .uri("/{type}?query={query}&fmt=json", type, query)
                .retrieve()
                .body(Map.class);
    }
}
