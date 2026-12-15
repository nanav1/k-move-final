package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.dto.album.AlbumDetailResponse;
import com.jpoparchive.back.music.dto.album.AlbumResponse;
import com.jpoparchive.back.music.dto.album.TrackResponse;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlbumService {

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

    // 앨범 상세 조회
    public AlbumDetailResponse getDetail(String mbid) {

        MbDetailResponses.ReleaseGroup result =
                musicBrainzClient.getReleaseGroup(mbid);

        MbSearchResponses.Artist artist =
                MusicBrainzUtils.firstArtist(result.artistCredits());

        String releaseId = getReleaseId(result.releases());

        List<TrackResponse> tracks = getTracks(releaseId);

        AlbumResponse album = new AlbumResponse(
                result.id(),
                result.title(),
                result.firstReleaseDate(),
                result.primaryType(),
                musicImageService.getAlbumCover(mbid),
                artist == null ? null : artist.id(),
                artist == null ? null : artist.name(),
                releaseId,
                tracks.size()
        );

        return new AlbumDetailResponse(album, tracks);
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

    // 발매판 수록곡 조회
    private List<TrackResponse> getTracks(String releaseId) {

        if (releaseId == null) {
            return List.of();
        }

        MbDetailResponses.Release release =
                musicBrainzClient.getRelease(releaseId);

        List<MbDetailResponses.Medium> media = release.media();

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
}