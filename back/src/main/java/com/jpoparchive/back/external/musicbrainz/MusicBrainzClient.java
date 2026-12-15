package com.jpoparchive.back.external.musicbrainz;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.common.http.ExternalRequestExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;

@Component
public class MusicBrainzClient {

    private final ExternalRequestExecutor requestExecutor;

    public MusicBrainzClient(ExternalRequestExecutor requestExecutor) {
        this.requestExecutor = requestExecutor;
    }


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
        return request(Map.class, "/{type}?query={query}&fmt=json", type, query);
    }
    public MbSearchResponses.ArtistSearch searchArtists(String query) {
        return request(MbSearchResponses.ArtistSearch.class,
                "/artist?query={query}&fmt=json", query);
    }

    public MbSearchResponses.ReleaseGroupSearch searchReleaseGroups(String query) {
        return request(MbSearchResponses.ReleaseGroupSearch.class,
                "/release-group?query={query}&fmt=json", query);
    }

    public MbSearchResponses.RecordingSearch searchRecordings(String query) {
        return request(MbSearchResponses.RecordingSearch.class,
                "/recording?query={query}&fmt=json", query);
    }

    public MbDetailResponses.Artist getArtist(String mbid) {
        return request(MbDetailResponses.Artist.class,
                "/artist/{mbid}?inc={inc}&fmt=json", mbid, "release-groups+aliases+url-rels");
    }

    public MbDetailResponses.ReleaseGroup getReleaseGroup(String mbid) {
        return request(MbDetailResponses.ReleaseGroup.class,
                "/release-group/{mbid}?inc={inc}&fmt=json", mbid, "artist-credits+releases+media");
    }

    public MbDetailResponses.Release getRelease(String mbid) {
        return request(MbDetailResponses.Release.class,
                "/release/{mbid}?inc={inc}&fmt=json", mbid, "recordings");
    }

    public MbDetailResponses.Recording getRecording(String mbid) {
        return request(MbDetailResponses.Recording.class,
                "/recording/{mbid}?inc={inc}&fmt=json", mbid,
                "artist-credits+releases+release-groups+url-rels");
    }

    // 기본 정보만 조회
    public Map<?,?> detail(String type, String mbid){
        return request(Map.class, "/{type}/{mbid}?fmt=json",type, mbid);
    }
    // 추가 정보 포함 상세 조회
    public Map<?,?> detail(String type, String mbid, String inc) {
        return request(Map.class,
                "/{type}/{mbid}?inc={inc}&fmt=json",
                type, mbid, inc);
    }

    // 공통 api 요청
    private synchronized <T> T request(Class<T> responseType, String uri, Object... variables) {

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

                T result = requestExecutor.get(client, responseType, uri, variables);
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
