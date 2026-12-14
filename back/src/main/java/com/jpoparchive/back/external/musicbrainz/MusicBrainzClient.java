package com.jpoparchive.back.external.musicbrainz;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Component
public class MusicBrainzClient {

    private static final long REQUEST_INTERVAL_MS = 1100L;
    private long lastRequestTime = 0L;

    private final RestClient client = RestClient.builder()
            .baseUrl("https://musicbrainz.org/ws/2")
            .defaultHeader(
                    "User-Agent",
                    "JPOPArchive/0.1 (contact: lee9883t@gmail.com)"
            )
            .build();

    // 검색
    public Map<?,?> search(String type, String query){
        return request("/{type}?query={query}&fmt=json", type, query);
    }
    // 기본 정보만 조회
    public Map<?,?> detail(String type, String mbid){
        return request("/{type}/{mbid}?fmt=json",type, mbid);
    }
    // 추가 정보 포함 상세 조회
    public Map<?,?> detail(String type, String mbid, String inc) {
        return request(
                "/{type}/{mbid}?inc={inc}&fmt=json",
                type, mbid, inc);
    }

    // 공통 api 요청
    private synchronized Map<?,?> request(String uri, Object... variables) {

        for (int i = 1; i<=3; i++) {

            long waitTime = REQUEST_INTERVAL_MS - (System.currentTimeMillis() - lastRequestTime);
            if(waitTime >0){
                try {
                    Thread.sleep(waitTime);
                } catch (InterruptedException e){
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            lastRequestTime = System.currentTimeMillis();

            try {
                System.out.println(i+"번째 요청" + lastRequestTime);

                Map<?,?> result = client.get()
                        .uri(uri, variables)
                        .retrieve()
                        .body(Map.class);
                System.out.println(i+"번째 요청 성공");

                return result;

            } catch (RestClientResponseException e){
                System.out.println(i+"번째 요청 실패");
                System.out.println(e.getStatusCode());
                System.out.println(e.getResponseHeaders());
                System.out.println(e.getResponseBodyAsString());
            }


            if(i == 3) break;
            try {
                Thread.sleep(1500);
            }catch (InterruptedException e){
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }


}
