package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MusicService {

    private final MusicBrainzClient musicBrainzClient;
    private final LuceneQueryBuilder luceneQueryBuilder;

    public MusicService(MusicBrainzClient musicBrainzClient, LuceneQueryBuilder luceneQueryBuilder){
        this.musicBrainzClient = musicBrainzClient;
        this.luceneQueryBuilder = luceneQueryBuilder;
    }
    // 검색
    public Map<?,?> search(SearchRequest request){
        String query = luceneQueryBuilder.build(
                request.type(), request.query());

        System.out.println("최종 검색 조건: " + query);
        return musicBrainzClient.search(request.type(), query);
    }
    // 상세 검색
    public Map<?,?> detail(String type, String mbid){
        // 아티스트 상세 조회
        if ("artist".equals(type)){
            return musicBrainzClient.detail(type, mbid, "release-groups");
        }

        // 앨범 상세 조회
        if ("release-group".equals(type)){
            Map<?,?> result = musicBrainzClient.detail(type, mbid, "releases+media");

            List<?> releases = (List<?>) result.get("releases");

            String releaseMbid = null;

            for (Object release : releases){
                Map<?,?> releaseMap = (Map<?,?>) release;

                if ("Official".equals(releaseMap.get("status"))){

                    List<?> media = (List<?>) releaseMap.get("media");

                    for (Object item : media){
                        Map<?,?> mediaMap = (Map<?,?>) item;

                        if ("CD".equals(mediaMap.get("format"))){
                            Number trackCount = (Number) mediaMap.get("track-count");

                            if (trackCount != null && trackCount.intValue() > 0){
                                releaseMbid = (String) releaseMap.get("id");
                                break;
                            }
                        }
                    }
                }


                if (releaseMbid != null){
                    break;
                }
            }

            // 공식 CD 발매판이 없을 경우 대체 발매판 선택
            if (releaseMbid == null){
                for (Object release : releases){
                    Map<?,?> releaseMap = (Map<?,?>) release;

                    List<?> media = (List<?>) releaseMap.get("media");

                    if (media == null){
                        continue;
                    }

                    for (Object item : media){
                        Map<?,?> mediaMap = (Map<?,?>) item;

                        Number trackCount = (Number) mediaMap.get("track-count");

                        if (trackCount != null && trackCount.intValue() > 0){
                            releaseMbid = (String) releaseMap.get("id");
                            break;
                        }
                    }

                    if (releaseMbid != null){
                        break;
                    }
                }
            }

            System.out.println("대표 발매판: " + releaseMbid);

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("album", result);
            response.put("representativeReleaseMbid", releaseMbid);

            if (releaseMbid != null){
                Map<?,?> releaseDetail = musicBrainzClient.detail(
                        "release", releaseMbid, "recordings");

                response.put("media", releaseDetail.get("media"));
            }

            return response;
        }

        // 곡 상세 조회
        if ("recording".equals(type)){
            Map<?,?> result = musicBrainzClient.detail(
                    type, mbid, "artist-credits+releases+release-groups");

            List<?> releases = (List<?>) result.get("releases");

            Map<String, Object> albums = new LinkedHashMap<>();

            if (releases != null){
                for (Object release : releases){
                    Map<?,?> releaseMap = (Map<?,?>) release;

                    Map<?,?> releaseGroup =
                            (Map<?,?>) releaseMap.get("release-group");

                    if (releaseGroup == null){
                        continue;
                    }

                    String albumMbid = (String) releaseGroup.get("id");

                    if (albumMbid != null){
                        albums.putIfAbsent(albumMbid, releaseGroup);
                    }
                }
            }

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("song", result);
            response.put("albums", albums.values());

            return response;
        }
        // 그 외 기본 정보
        return musicBrainzClient.detail(type, mbid);
    }
}
