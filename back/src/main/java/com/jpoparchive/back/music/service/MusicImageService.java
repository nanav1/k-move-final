package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.external.coverart.CoverArtClient;
import com.jpoparchive.back.external.spotify.SpotifyClient;
import com.jpoparchive.back.external.spotify.dto.SpotifyOEmbedResponse;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;

import com.jpoparchive.back.music.entity.Artist;
import com.jpoparchive.back.music.entity.Song;

import com.jpoparchive.back.music.repository.ArtistRepository;
import com.jpoparchive.back.music.repository.SongRepository;

import com.jpoparchive.back.music.util.MusicBrainzUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;


@Slf4j
@Service
@RequiredArgsConstructor
public class MusicImageService {

    private final SpotifyClient spotifyClient;
    private final CoverArtClient coverArtClient;

    private final MusicBrainzClient musicBrainzClient;

    private final ArtistRepository artistRepository;
    private final SongRepository songRepository;


    // Spotify 이미지 조회
    public String getSpotifyImage(String spotifyUrl) {

        if (spotifyUrl == null || spotifyUrl.isBlank()) {
            return null;
        }

        try {

            SpotifyOEmbedResponse response =
                    spotifyClient.getImage(spotifyUrl);

            return response == null
                    ? null
                    : response.thumbnailUrl();

        } catch (BusinessException e) {

            log.warn(
                    "Spotify 이미지 조회 실패: {}",
                    spotifyUrl
            );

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


    // 검색 결과 이미지 조회
    public String getImage(String type, String mbid) {

        if (type == null
                || mbid == null
                || !mbid.matches(
                "[0-9a-fA-F]{8}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{12}"
        )) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        return switch (type) {

            case "artist" -> getArtistImage(mbid);

            case "release-group" -> getAlbumCover(mbid);

            case "recording" -> getSongImage(mbid);

            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        };
    }


    // 아티스트 이미지 조회
    private String getArtistImage(String mbid) {

        // 기존 DB 이미지 재사용
        String storedImage = artistRepository
                .findById(mbid)
                .map(Artist::getImageUrl)
                .orElse(null);

        if (hasImage(storedImage)) {
            return storedImage;
        }

        // MusicBrainz 관계 정보 조회
        MbDetailResponses.Artist artist =
                musicBrainzClient.getArtist(mbid);

        // Spotify URL 추출
        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(
                        artist.relations(),
                        "artist"
                );

        return getSpotifyImage(spotifyUrl);
    }


    // 곡 이미지 조회
    private String getSongImage(String mbid) {

        // 기존 DB 이미지 재사용
        Song stored = songRepository.findById(mbid)
                .orElse(null);

        if (stored != null) {

            if (hasImage(stored.getImageUrl())) {
                return stored.getImageUrl();
            }

            // 기존 Spotify 주소 재사용
            String imageUrl =
                    getSpotifyImage(
                            stored.getImageSourceUrl()
                    );

            if (hasImage(imageUrl)) {
                return imageUrl;
            }
        }

        // MusicBrainz 관계 정보 조회
        MbDetailResponses.Recording recording =
                musicBrainzClient.getRecording(mbid);

        // Spotify URL 추출
        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(
                        recording.relations(),
                        "track"
                );

        String imageUrl = getSpotifyImage(spotifyUrl);

        if (hasImage(imageUrl)) {
            return imageUrl;
        }

        // Spotify 이미지가 없는 경우 수록 앨범 커버 사용
        if (recording.releases() != null) {

            for (MbDetailResponses.Release release
                    : recording.releases()) {

                if (release.releaseGroup() != null
                        && release.releaseGroup().id() != null) {

                    return getAlbumCover(
                            release.releaseGroup().id()
                    );
                }
            }
        }

        return null;
    }


    // 이미지 주소 존재 여부
    private boolean hasImage(String imageUrl) {

        return imageUrl != null
                && !imageUrl.isBlank();
    }
}