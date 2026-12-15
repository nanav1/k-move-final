package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.artist.ArtistDetailResponse;
import com.jpoparchive.back.music.dto.artist.ArtistResponse;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ArtistService {

    private static final int RECENT_ALBUM_COUNT = 3;
    private static final int ALBUM_PAGE_SIZE = 100;

    private static final Comparator<MbDetailResponses.ReleaseGroup>
            ALBUM_ORDER = Comparator
            .comparing(
                    MbDetailResponses.ReleaseGroup::firstReleaseDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            )
            .thenComparing(MbDetailResponses.ReleaseGroup::id);

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;

    // 아티스트 상세 조회
    public ArtistDetailResponse getDetail(String mbid) {
        return new ArtistDetailResponse(
                getArtistInfo(mbid),
                getRecentAlbums(mbid)
        );
    }

    // 아티스트 기본 정보 조회
    public ArtistResponse getArtistInfo(String mbid) {
        MbDetailResponses.Artist result =
                musicBrainzClient.getArtist(mbid);

        String spotifyUrl = MusicBrainzUtils.findSpotifyUrl(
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

    // 최근 음반 조회
    public List<AlbumSummary> getRecentAlbums(String mbid) {
        return getReleaseGroups(mbid, ALBUM_PAGE_SIZE, 0)
                .stream()
                .sorted(ALBUM_ORDER)
                .limit(RECENT_ALBUM_COUNT)
                .map(this::toAlbumSummary)
                .toList();
    }

    // 아티스트 음반 목록 조회
    public List<AlbumSummary> getAlbums(
            String mbid, int limit, int offset) {

        return getReleaseGroups(mbid, limit, offset)
                .stream()
                .sorted(ALBUM_ORDER)
                .map(this::toAlbumSummary)
                .toList();
    }

    // 외부 음반 목록 조회
    private List<MbDetailResponses.ReleaseGroup> getReleaseGroups(
            String mbid, int limit, int offset) {

        MbDetailResponses.ReleaseGroupList result =
                musicBrainzClient.getArtistReleaseGroups(
                        mbid, limit, offset);

        return result.releaseGroups() == null
                ? List.of()
                : result.releaseGroups();
    }

    // 음반 응답 변환
    private AlbumSummary toAlbumSummary(
            MbDetailResponses.ReleaseGroup album) {

        return new AlbumSummary(
                album.id(),
                album.title(),
                album.firstReleaseDate(),
                album.primaryType(),
                musicImageService.getAlbumCover(album.id())
        );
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

    // 데뷔 연도 추출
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