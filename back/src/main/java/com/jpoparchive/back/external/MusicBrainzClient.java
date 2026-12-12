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

        for (int i = 1; i<=3; i++) {
            try {
                System.out.println(i+"번째 요청");

                Map<?,?> result = client.get()
                        .uri("/{type}?query={query}&fmt=json", type, query)
                        .retrieve()
                        .body(Map.class);

                System.out.println(i+"번째 요청 성공");
            } catch (Exception e){
                System.out.println(i+"번째 요청 실패");
                System.out.println(e.getMessage());
            }

            try {
                Thread.sleep(1500);
            }catch (InterruptedException e){
                Thread.currentThread().interrupt();
                break;
            }
        }
        return null;
    }
}
