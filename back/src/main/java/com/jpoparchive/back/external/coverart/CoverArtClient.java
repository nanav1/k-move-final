package com.jpoparchive.back.external.coverart;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.net.http.HttpClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.util.Map;

@Component
public class CoverArtClient {

    private final RestClient client = RestClient.builder()
            .baseUrl("https://coverartarchive.org")
            .requestFactory(new JdkClientHttpRequestFactory(
                    HttpClient.newBuilder()
                            .followRedirects(HttpClient.Redirect.NORMAL)
                            .build()
            ))
            .build();

    public Map<?,?> getCoverArt(String mbid){
    return client.get()
            .uri("/release-group/{mbid}", mbid)
            .retrieve().body(Map.class);
    }
}
