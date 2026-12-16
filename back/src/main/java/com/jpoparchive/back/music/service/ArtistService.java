package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.artist.ArtistDetailResponse;
import com.jpoparchive.back.music.dto.artist.ArtistResponse;
import com.jpoparchive.back.music.entity.Artist;
import com.jpoparchive.back.music.repository.ArtistRepository;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.jpoparchive.back.music.dto.artist.ArtistAlbumsResponse;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArtistService {

    private static final int RECENT_ALBUM_COUNT = 3;
    private static final int ALBUM_PAGE_SIZE = 100;

    // DB 데이터 갱신 주기
    private static final int INFO_TTL_DAYS = 7;
    private static final int IMAGE_TTL_DAYS = 1;

    private static final Comparator<MbDetailResponses.ReleaseGroup>
            ALBUM_ORDER = Comparator
            .comparing(
                    MbDetailResponses.ReleaseGroup::firstReleaseDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            )
            .thenComparing(MbDetailResponses.ReleaseGroup::id);

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;
    private final ArtistRepository artistRepository;
    private final MusicPersistenceService musicPersistenceService;

    private final FavoriteLookupService favoriteLookupService;



    // 아티스트 상세 조회
    public ArtistDetailResponse getDetail(String mbid) {
        return new ArtistDetailResponse(
                getArtistInfo(mbid),
                getRecentAlbums(mbid)
        );
    }

    // 아티스트 기본 정보 조회
    public ArtistResponse getArtistInfo(String mbid) {

        Artist stored = artistRepository.findById(mbid)
                .orElse(null);

        // 미등록 아티스트는 외부 조회만 수행
        if (stored == null) {
            return getExternalArtistInfo(mbid);
        }

        boolean infoExpired = isExpired(
                stored.getSyncedAt(), INFO_TTL_DAYS);

        boolean imageExpired = isExpired(
                stored.getImageSyncedAt(), IMAGE_TTL_DAYS);

        // 유효기간 이내의 DB 데이터 재사용
        if (!infoExpired && !imageExpired) {
            return toArtistResponse(stored);
        }

        try {
            MbDetailResponses.Artist source =
                    musicBrainzClient.getArtist(mbid);

            // 이미지 유효기간이 지난 경우에만 조회
            String imageUrl = imageExpired
                    ? getArtistImage(source)
                    : null;

            if (infoExpired) {
                stored = musicPersistenceService.saveArtist(
                        source, imageUrl);
            } else if (imageUrl != null && !imageUrl.isBlank()) {
                stored = musicPersistenceService.updateArtistImage(
                        mbid, imageUrl);
            }

        } catch (BusinessException e) {
            // 외부 조회 실패 시 기존 DB 정보 유지
            log.warn(
                    "Artist refresh failed. mbid={}",
                    mbid
            );
        }

        return toArtistResponse(stored);
    }

    // 사용자 활동에 필요한 아티스트 정보 확보
    public Artist ensureArtist(String mbid) {

        return artistRepository.findById(mbid)
                .orElseGet(() -> {
                    MbDetailResponses.Artist source =
                            musicBrainzClient.getArtist(mbid);

                    return musicPersistenceService.saveArtist(
                            source,
                            getArtistImage(source)
                    );
                });
    }

    // 미등록 아티스트 외부 정보 조회
    private ArtistResponse getExternalArtistInfo(String mbid) {

        MbDetailResponses.Artist source =
                musicBrainzClient.getArtist(mbid);

        String begin = source.lifeSpan() == null
                ? null
                : source.lifeSpan().begin();

        return new ArtistResponse(
                source.id(),
                source.name(),
                source.country(),
                parseYear(begin),
                getArtistImage(source),
                favoriteLookupService.isFavorite(source.id()),
                getAliases(source.aliases())
        );
    }

    // DB 아티스트 정보 응답 변환
    private ArtistResponse toArtistResponse(Artist artist) {

        return new ArtistResponse(
                artist.getArtistId(),
                artist.getName(),
                artist.getCountry(),
                parseYear(artist.getBeginDate()),
                artist.getImageUrl(),
                favoriteLookupService.isFavorite(artist.getArtistId()),
                artist.getAliases() == null
                        ? List.of()
                        : artist.getAliases()
        );
    }

    // 아티스트 이미지 조회
    private String getArtistImage(
            MbDetailResponses.Artist source) {

        String spotifyUrl = MusicBrainzUtils.findSpotifyUrl(
                source.relations(), "artist");

        return musicImageService.getSpotifyImage(spotifyUrl);
    }

    // DB 데이터 유효기간 확인
    private boolean isExpired(
            LocalDateTime syncedAt, int ttlDays) {

        return syncedAt == null
                || !syncedAt.plusDays(ttlDays)
                .isAfter(LocalDateTime.now());
    }

    // 최근 음반 조회
    public List<AlbumSummary> getRecentAlbums(String mbid) {

        MbDetailResponses.ReleaseGroupList result =
                musicBrainzClient.getArtistReleaseGroups(
                        mbid, "all", 20, 0
                );

        return result.releaseGroups() == null
                ? List.of()
                : result.releaseGroups()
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

    // 아티스트별 음반 목록 및 페이지 조회
    public ArtistAlbumsResponse getAlbums(
            String mbid,
            String type,
            int limit,
            int offset
    ) {

        ArtistResponse artist = getArtistInfo(mbid);

        MbDetailResponses.ReleaseGroupList result =
                musicBrainzClient.getArtistReleaseGroups(
                        mbid, type, limit, offset
                );

        List<AlbumSummary> albums =
                result.releaseGroups() == null
                        ? List.of()
                        : result.releaseGroups()
                        .stream()
                        .sorted(ALBUM_ORDER)
                        .map(this::toAlbumSummary)
                        .toList();

        // 전체 음반 수를 기준으로 다음 페이지 존재 여부 확인
        boolean hasMore =
                !albums.isEmpty()
                        && (long) offset + albums.size() < result.count();

        return new ArtistAlbumsResponse(
                artist.artistId(),
                artist.name(),
                artist.imageUrl(),
                albums,
                hasMore
        );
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