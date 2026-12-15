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

    public ArtistDetailResponse getDetail(String mbid) {

        MbDetailResponses.Artist result = musicBrainzClient.getArtist(mbid);

        String spotifyUrl =
                MusicBrainzUtils.findSpotifyUrl(result.relations(), "artist");

        String imageUrl = musicImageService.getSpotifyImage(spotifyUrl);

        String begin = result.lifeSpan() == null
                ? null
                : result.lifeSpan().begin();

        ArtistResponse artist = new ArtistResponse(
                result.id(),
                result.name(),
                result.country(),
                parseYear(begin),
                imageUrl,
                false,
                getAliases(result.aliases())
        );

        List<AlbumSummary> recentAlbums =
                getRecentAlbums(result.releaseGroups());

        return new ArtistDetailResponse(artist, recentAlbums);
    }

    // 별칭 추출
    private List<String> getAliases(List<MbDetailResponses.Alias> aliases) {

        List<String> aliasList = new ArrayList<>();

        if (aliases == null) {
            return aliasList;
        }

        for (MbDetailResponses.Alias alias : aliases) {
            aliasList.add(alias.name());
        }

        return aliasList;
    }

    // 최근 앨범 목록
    private List<AlbumSummary> getRecentAlbums(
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

        List<AlbumSummary> recentAlbums = new ArrayList<>();

        for (int i = 0; i < Math.min(3, sortedAlbums.size()); i++) {

            MbDetailResponses.ReleaseGroup album = sortedAlbums.get(i);

            recentAlbums.add(new AlbumSummary(
                    album.id(),
                    album.title(),
                    album.firstReleaseDate(),
                    album.primaryType(),
                    musicImageService.getAlbumCover(album.id())
            ));
        }

        return recentAlbums;
    }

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