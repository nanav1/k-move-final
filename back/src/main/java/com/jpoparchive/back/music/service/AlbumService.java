package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.dto.album.AlbumDetailResponse;
import com.jpoparchive.back.music.dto.album.AlbumResponse;
import com.jpoparchive.back.music.dto.album.TrackResponse;
import com.jpoparchive.back.music.entity.Album;
import com.jpoparchive.back.music.entity.AlbumRelease;
import com.jpoparchive.back.music.entity.AlbumTrack;
import com.jpoparchive.back.music.entity.ArtistCredit;
import com.jpoparchive.back.music.repository.AlbumRepository;
import com.jpoparchive.back.music.repository.AlbumReleaseRepository;
import com.jpoparchive.back.music.repository.AlbumTrackRepository;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlbumService {

    // 앨범 및 발매판 DB 갱신 주기
    private static final int INFO_TTL_DAYS = 30;

    private static final Comparator<MbDetailResponses.Release>
            RELEASE_ORDER = Comparator
            .comparingInt((MbDetailResponses.Release release) ->
                    "Official".equalsIgnoreCase(release.status()) ? 0 : 1)
            .thenComparingInt(release ->
                    "JP".equalsIgnoreCase(release.country()) ? 0 : 1)
            .thenComparing(
                    release -> release.date() == null || release.date().isBlank()
                            ? null : release.date(),
                    Comparator.nullsLast(Comparator.naturalOrder())
            )
            .thenComparing(MbDetailResponses.Release::id);

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;
    private final MusicPersistenceService musicPersistenceService;
    private final AlbumRepository albumRepository;
    private final AlbumReleaseRepository albumReleaseRepository;
    private final AlbumTrackRepository albumTrackRepository;

    // 앨범 상세 조회
    public AlbumDetailResponse getDetail(String mbid) {

        Album stored = albumRepository.findById(mbid)
                .orElse(null);

        // 미등록 앨범은 외부 조회만 수행
        if (stored == null) {
            return getExternalDetail(mbid, false, null);
        }

        String releaseId = stored.getRepresentativeReleaseId();

        AlbumRelease release = releaseId == null
                ? null
                : albumReleaseRepository.findById(releaseId)
                .orElse(null);

        boolean albumExpired = isExpired(stored.getSyncedAt());

        boolean releaseExpired = release == null
                || isExpired(release.getSyncedAt());

        // 유효기간 이내의 DB 데이터 재사용
        if (!albumExpired && !releaseExpired) {
            return toStoredDetail(stored);
        }

        try {
            // DB에 저장된 대표 발매판 우선 재사용
            return getExternalDetail(mbid, true, releaseId);

        } catch (BusinessException e) {

            // 외부 조회 실패 시 기존 DB 정보 유지
            log.warn("Album refresh failed. mbid={}", mbid);

            return toStoredDetail(stored);
        }
    }

    // 사용자 활동에 필요한 앨범 및 발매판 정보 확보
    public void ensureAlbum(String albumId, String releaseId) {

        boolean albumExists =
                albumRepository.existsById(albumId);

        if (albumExists && releaseId == null) {
            return;
        }

        if (albumExists && releaseId != null
                && albumReleaseRepository
                .existsByReleaseIdAndAlbum_AlbumId(
                        releaseId, albumId)) {
            return;
        }

        MbDetailResponses.ReleaseGroup album =
                musicBrainzClient.getReleaseGroup(albumId);

        String imageUrl =
                musicImageService.getAlbumCover(albumId);

        String representativeId = getReleaseId(album.releases());

        String targetReleaseId = releaseId == null
                ? representativeId
                : releaseId;

        if (targetReleaseId == null) {
            musicPersistenceService.saveAlbum(album, imageUrl);
            return;
        }

        MbDetailResponses.Release release =
                musicBrainzClient.getRelease(targetReleaseId);

        validateRelease(album, release);

        musicPersistenceService.saveAlbumDetail(
                album,
                release,
                imageUrl,
                targetReleaseId.equals(representativeId)
        );
    }

    // 외부 앨범 상세 조회 및 기존 DB 데이터 갱신
    private AlbumDetailResponse getExternalDetail(
            String mbid,
            boolean persist,
            String storedReleaseId
    ) {

        MbDetailResponses.ReleaseGroup result =
                musicBrainzClient.getReleaseGroup(mbid);

        MbSearchResponses.Artist artist =
                MusicBrainzUtils.firstArtist(result.artistCredits());

        String imageUrl =
                musicImageService.getAlbumCover(mbid);

        String releaseId = storedReleaseId != null
                ? storedReleaseId
                : getReleaseId(result.releases());

        List<TrackResponse> tracks = List.of();

        if (releaseId != null) {

            MbDetailResponses.Release release =
                    musicBrainzClient.getRelease(releaseId);

            validateRelease(result, release);

            tracks = toExternalTracks(release.media());

            // 기존 DB에 등록된 앨범만 갱신
            if (persist) {
                musicPersistenceService.saveAlbumDetail(
                        result,
                        release,
                        imageUrl,
                        true
                );
            }

        } else if (persist) {
            musicPersistenceService.saveAlbum(result, imageUrl);
        }

        AlbumResponse album = new AlbumResponse(
                result.id(),
                result.title(),
                result.firstReleaseDate(),
                result.primaryType(),
                imageUrl,
                artist == null ? null : artist.id(),
                artist == null ? null : artist.name(),
                releaseId,
                tracks.size()
        );

        return new AlbumDetailResponse(album, tracks);
    }

    // DB 앨범 상세 정보 응답 변환
    private AlbumDetailResponse toStoredDetail(Album stored) {

        List<ArtistCredit> credits = stored.getArtistCredits();

        ArtistCredit artist = credits == null || credits.isEmpty()
                ? null
                : credits.get(0);

        String releaseId = stored.getRepresentativeReleaseId();

        List<TrackResponse> tracks = releaseId == null
                ? List.of()
                : albumTrackRepository
                .findAllByRelease_ReleaseIdOrderByDiscNoAscTrackPositionAsc(
                        releaseId)
                .stream()
                .map(this::toStoredTrack)
                .toList();

        AlbumResponse album = new AlbumResponse(
                stored.getAlbumId(),
                stored.getName(),
                stored.getFirstReleaseDate(),
                stored.getAlbumType(),
                stored.getImageUrl(),
                artist == null ? null : artist.artistId(),
                artist == null ? null : artist.name(),
                releaseId,
                tracks.size()
        );

        return new AlbumDetailResponse(album, tracks);
    }

    // DB 수록곡 응답 변환
    private TrackResponse toStoredTrack(AlbumTrack track) {

        return new TrackResponse(
                track.getTrackId(),
                track.getSong() == null
                        ? null : track.getSong().getSongId(),
                track.getDiscNo(),
                track.getTrackNumber(),
                track.getTrackPosition(),
                track.getTitle(),
                track.getDurationMs() == null
                        ? null : track.getDurationMs().longValue()
        );
    }

    // 외부 수록곡 응답 변환
    private List<TrackResponse> toExternalTracks(
            List<MbDetailResponses.Medium> media) {

        if (media == null || media.isEmpty()) {
            return List.of();
        }

        List<TrackResponse> tracks = new ArrayList<>();

        for (MbDetailResponses.Medium disc : media) {

            if (disc == null || disc.tracks() == null) {
                continue;
            }

            for (MbDetailResponses.Track track : disc.tracks()) {

                MbDetailResponses.Recording recording =
                        track.recording();

                tracks.add(new TrackResponse(
                        track.id(),
                        recording == null ? null : recording.id(),
                        disc.position(),
                        track.number(),
                        track.position(),
                        track.title(),
                        track.length()
                ));
            }
        }

        // 디스크 및 트랙 순서 유지
        tracks.sort(Comparator
                .comparing(
                        TrackResponse::discNo,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
                .thenComparing(
                        TrackResponse::trackPosition,
                        Comparator.nullsLast(Comparator.naturalOrder())
                )
        );

        return tracks;
    }

    // 대표 발매판 선정
    private String getReleaseId(
            List<MbDetailResponses.Release> releases) {

        if (releases == null || releases.isEmpty()) {
            return null;
        }

        return releases.stream()
                .filter(release ->
                        release != null && release.id() != null)
                .min(RELEASE_ORDER)
                .map(MbDetailResponses.Release::id)
                .orElse(null);
    }

    // 발매판 소속 앨범 검증
    private void validateRelease(
            MbDetailResponses.ReleaseGroup album,
            MbDetailResponses.Release release) {

        if (release.releaseGroup() == null
                || !album.id().equals(release.releaseGroup().id())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
    }

    // DB 데이터 유효기간 확인
    private boolean isExpired(LocalDateTime syncedAt) {

        return syncedAt == null
                || !syncedAt.plusDays(INFO_TTL_DAYS)
                .isAfter(LocalDateTime.now());
    }
}