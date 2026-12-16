package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.external.coverart.CoverArtClient;
import com.jpoparchive.back.external.spotify.SpotifyClient;
import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MusicImageService {

    private final SpotifyClient spotifyClient;
    private final CoverArtClient coverArtClient;

    // Spotify 이미지 조회
    public String getSpotifyImage(String spotifyUrl) {

        if (spotifyUrl == null || spotifyUrl.isBlank()) {
            return null;
        }

        try {
            SpotifyOEmbedResponse response = spotifyClient.getImage(spotifyUrl);

            return response == null ? null : response.thumbnailUrl();

        } catch (BusinessException e) {
            log.warn("Spotify 이미지 조회 실패: {}", spotifyUrl);
            return null;
        }
    }

    // 앨범 커버 URL 생성
    public String getAlbumCover(String albumId) {

        if (albumId == null || albumId.isBlank()) {
            return null;
        }

        return coverArtClient.getCoverUrl(albumId);
    }
}