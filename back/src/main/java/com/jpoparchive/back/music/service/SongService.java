package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.song.SongDetailResponse;
import com.jpoparchive.back.music.dto.song.SongResponse;
import com.jpoparchive.back.music.entity.ArtistCredit;
import com.jpoparchive.back.music.entity.Song;
import com.jpoparchive.back.music.repository.SongRepository;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SongService {

    // 곡 정보 DB 갱신 주기
    private static final int INFO_TTL_DAYS = 30;

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;
    private final MusicPersistenceService musicPersistenceService;
    private final SongRepository songRepository;

    // 곡 상세 조회
    public SongDetailResponse getDetail(String mbid) {

        Song stored = songRepository.findById(mbid)
                .orElse(null);

        // 미등록 곡은 외부 조회만 수행
        if (stored == null) {
            return getExternalDetail(mbid, false);
        }

        try {

            // 기본 정보만 저장되었거나 유효기간이 지난 경우 갱신
            if (isExpired(stored.getSyncedAt())) {
                return getExternalDetail(mbid, true);
            }

            // 수록 앨범 목록은 외부 API 캐시 활용
            MbDetailResponses.Recording source =
                    musicBrainzClient.getRecording(mbid);

            return new SongDetailResponse(
                    toStoredSong(stored),
                    getAlbums(source.releases())
            );

        } catch (BusinessException e) {

            // 외부 조회 실패 시 기존 DB 정보 유지
            log.warn("Song lookup failed. mbid={}", mbid);

            return new SongDetailResponse(
                    toStoredSong(stored),
                    List.of()
            );
        }
    }

    // 사용자 활동에 필요한 곡 정보 확보
    public void ensureSong(String mbid) {

        if (songRepository.findById(mbid)
                .filter(song -> song.getSyncedAt() != null)
                .isPresent()) {
            return;
        }

        getExternalDetail(mbid, true);
    }

    // 외부 곡 상세 조회 및 기존 DB 데이터 갱신
    private SongDetailResponse getExternalDetail(
            String mbid,
            boolean persist
    ) {

        MbDetailResponses.Recording source =
                musicBrainzClient.getRecording(mbid);

        MbSearchResponses.Artist artist =
                MusicBrainzUtils.firstArtist(
                        source.artistCredits());

        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(
                        source.relations(), "track");

        String imageUrl =
                musicImageService.getSpotifyImage(spotifyUrl);

        SongResponse song;

        if (persist) {

            Song saved = musicPersistenceService.saveSong(
                    source,
                    imageUrl,
                    spotifyUrl
            );

            song = toStoredSong(saved);

        } else {

            song = new SongResponse(
                    source.id(),
                    source.title(),
                    artist == null ? null : artist.id(),
                    artist == null ? null : artist.name(),
                    source.firstReleaseDate(),
                    source.length(),
                    imageUrl,
                    spotifyUrl
            );
        }

        return new SongDetailResponse(
                song,
                getAlbums(source.releases())
        );
    }

    // DB 곡 정보 응답 변환
    private SongResponse toStoredSong(Song song) {

        List<ArtistCredit> credits =
                song.getArtistCredits();

        ArtistCredit artist =
                credits == null || credits.isEmpty()
                        ? null : credits.get(0);

        return new SongResponse(
                song.getSongId(),
                song.getName(),
                artist == null ? null : artist.artistId(),
                artist == null ? null : artist.name(),
                song.getFirstReleaseDate(),
                song.getDurationMs() == null
                        ? null : song.getDurationMs().longValue(),
                song.getImageUrl(),
                song.getImageSourceUrl()
        );
    }

    // 수록 앨범 목록
    private List<AlbumSummary> getAlbums(
            List<MbDetailResponses.Release> releases) {

        Map<String, AlbumSummary> albums =
                new LinkedHashMap<>();

        if (releases == null) {
            return List.of();
        }

        for (MbDetailResponses.Release release : releases) {

            MbDetailResponses.ReleaseGroup releaseGroup =
                    release.releaseGroup();

            if (releaseGroup == null
                    || releaseGroup.id() == null) {
                continue;
            }

            String albumId = releaseGroup.id();

            if (albums.containsKey(albumId)) {
                continue;
            }

            albums.put(albumId, new AlbumSummary(
                    albumId,
                    releaseGroup.title(),
                    releaseGroup.firstReleaseDate(),
                    releaseGroup.primaryType(),
                    musicImageService.getAlbumCover(albumId)
            ));
        }

        return new ArrayList<>(albums.values());
    }

    // DB 데이터 유효기간 확인
    private boolean isExpired(LocalDateTime syncedAt) {

        return syncedAt == null
                || !syncedAt.plusDays(INFO_TTL_DAYS)
                .isAfter(LocalDateTime.now());
    }
}