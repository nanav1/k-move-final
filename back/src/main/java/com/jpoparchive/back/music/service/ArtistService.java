package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.artist.ArtistDetailResponse;
import com.jpoparchive.back.music.dto.artist.ArtistResponse;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ArtistService {

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;

    // 아티스트 상세 조회
    public ArtistDetailResponse getDetail(String mbid) {
        ArtistResponse artist = getArtistInfo(mbid);

        List<AlbumSummary> recentAlbums =
                getAlbums(mbid, 100, 0)
                        .stream()
                        .limit(3)
                        .toList();

        return new ArtistDetailResponse(artist, recentAlbums);
    }

    // 아티스트 기본 정보 조회
    public ArtistResponse getArtistInfo(String mbid) {
        MbDetailResponses.Artist result =
                musicBrainzClient.getArtist(mbid);

        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(
                        result.relations(), "artist");

        String imageUrl =
                musicImageService.getSpotifyImage(spotifyUrl);

        String begin = result.lifeSpan() == null
                ? null
                : result.lifeSpan().begin();

        return new ArtistResponse(
                result.id(),
                result.name(),
                result.country(),
                parseYear(begin),
                imageUrl,
                false,
                getAliases(result.aliases())
        );
    }

    // 아티스트 음반 목록 조회
    public List<AlbumSummary> getAlbums(
            String mbid, int limit, int offset) {

        MbDetailResponses.ReleaseGroupList result =
                musicBrainzClient.getArtistReleaseGroups(
                        mbid, limit, offset);

        return toAlbumSummaries(result.releaseGroups());
    }

    // 별칭 추출
    private List<String> getAliases(
            List<MbDetailResponses.Alias> aliases) {

        if (aliases == null) {
            return List.of();
        }

        return aliases.stream()
                .map(MbDetailResponses.Alias::name)
                .toList();
    }

    // 음반 목록 변환 및 정렬
    private List<AlbumSummary> toAlbumSummaries(
            List<MbDetailResponses.ReleaseGroup> releaseGroups) {

        if (releaseGroups == null) {
            return List.of();
        }

        List<MbDetailResponses.ReleaseGroup> sortedAlbums =
                new ArrayList<>(releaseGroups);

        sortedAlbums.sort(Comparator.comparing(
                MbDetailResponses.ReleaseGroup::firstReleaseDate,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));

        return sortedAlbums.stream()
                .map(album -> new AlbumSummary(
                        album.id(),
                        album.title(),
                        album.firstReleaseDate(),
                        album.primaryType(),
                        musicImageService.getAlbumCover(album.id())
                ))
                .toList();
    }

    // 활동 시작 연도 추출
    private Integer parseYear(String begin) {
        if (begin == null || begin.length() < 4) {
            return null;
        }

        try {
            return Integer.parseInt(begin.substring(0, 4));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}