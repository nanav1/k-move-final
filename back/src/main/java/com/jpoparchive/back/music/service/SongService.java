package com.jpoparchive.back.music.service;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbDetailResponses;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.song.SongDetailResponse;
import com.jpoparchive.back.music.dto.song.SongResponse;
import com.jpoparchive.back.music.util.MusicBrainzUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SongService {

    private final MusicBrainzClient musicBrainzClient;
    private final MusicImageService musicImageService;

    public SongDetailResponse getDetail(String mbid) {

        MbDetailResponses.Recording result =
                musicBrainzClient.getRecording(mbid);

        MbSearchResponses.Artist artist =
                MusicBrainzUtils.firstArtist(result.artistCredits());

        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(result.relations(), "track");

        String imageUrl = musicImageService.getSpotifyImage(spotifyUrl);

        SongResponse song = new SongResponse(
                result.id(),
                result.title(),
                artist == null ? null : artist.id(),
                artist == null ? null : artist.name(),
                result.firstReleaseDate(),
                result.length(),
                imageUrl,
                spotifyUrl
        );

        return new SongDetailResponse(song, getAlbums(result.releases()));
    }

    // 수록 앨범 목록
    private List<AlbumSummary> getAlbums(
            List<MbDetailResponses.Release> releases) {

        Map<String, AlbumSummary> albums = new LinkedHashMap<>();

        if (releases == null) {
            return List.of();
        }

        for (MbDetailResponses.Release release : releases) {

            MbDetailResponses.ReleaseGroup releaseGroup =
                    release.releaseGroup();

            if (releaseGroup == null || releaseGroup.id() == null) {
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
}