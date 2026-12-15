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
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlbumService {

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;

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

    // 발매판 ID 추출
    private String getReleaseId(List<MbDetailResponses.Release> releases) {

        if (releases == null || releases.isEmpty()) {
            return null;
        }

        return releases.get(0).id();
    }

    // 발매판 수록곡 조회
    private List<TrackResponse> getTracks(String releaseId) {

        List<TrackResponse> tracks = new ArrayList<>();

        if (releaseId == null) {
            return tracks;
        }

        MbDetailResponses.Release release =
                musicBrainzClient.getRelease(releaseId);

        List<MbDetailResponses.Medium> media = release.media();

        if (media == null || media.isEmpty()) {
            return tracks;
        }

        MbDetailResponses.Medium firstDisc = media.get(0);

        if (firstDisc == null || firstDisc.tracks() == null) {
            return tracks;
        }

        for (MbDetailResponses.Track track : firstDisc.tracks()) {

            MbDetailResponses.Recording recording = track.recording();

            tracks.add(new TrackResponse(
                    track.id(),
                    recording == null ? null : recording.id(),
                    firstDisc.position(),
                    track.number(),
                    track.position(),
                    track.title(),
                    track.length()
            ));
        }

        return tracks;
    }
}