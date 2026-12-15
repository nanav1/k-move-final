package com.jpoparchive.back.external.coverart;

import org.springframework.stereotype.Component;

@Component
public class CoverArtClient {

    private static final String BASE_URL =
            "https://coverartarchive.org";

    // 앨범 커버 이미지 URL 생성
    public String getCoverUrl(String albumId) {
        return BASE_URL + "/release-group/" + albumId + "/front-500";
    }
}