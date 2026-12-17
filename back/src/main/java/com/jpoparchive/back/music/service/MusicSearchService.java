package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;

import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.dto.search.AlbumSearchItem;
import com.jpoparchive.back.music.dto.search.ArtistSearchItem;
import com.jpoparchive.back.music.dto.search.SearchResponse;
import com.jpoparchive.back.music.dto.search.SongSearchItem;

import com.jpoparchive.back.music.entity.Artist;
import com.jpoparchive.back.music.entity.Album;
import com.jpoparchive.back.music.entity.Song;

import com.jpoparchive.back.music.repository.ArtistRepository;
import com.jpoparchive.back.music.repository.AlbumRepository;
import com.jpoparchive.back.music.repository.SongRepository;

import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import com.jpoparchive.back.music.search.SearchCandidate;
import com.jpoparchive.back.music.search.SearchKeywordExpander;
import com.jpoparchive.back.music.util.MusicBrainzUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


@Slf4j
@Service
@RequiredArgsConstructor
public class MusicSearchService {

    private final MusicBrainzClient musicBrainzClient;
    private final LuceneQueryBuilder luceneQueryBuilder;
    private final SearchKeywordExpander searchKeywordExpander;
    private final FavoriteLookupService favoriteLookupService;

    private final MusicImageService musicImageService;

    private final ArtistRepository artistRepository;
    private final AlbumRepository albumRepository;
    private final SongRepository songRepository;


    // 검색 요청 처리
    public SearchResponse<?> search(SearchRequest request) {

        String type = request.type();

        if (type == null
                || request.query() == null
                || request.query().isBlank()) {

            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        if (!List.of(
                "artist",
                "release-group",
                "recording"
        ).contains(type)) {

            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        Set<SearchCandidate> keywords =
                searchKeywordExpander.expand(
                        type,
                        request.query()
                );

        String query =
                luceneQueryBuilder.build(type, keywords);

        log.info("최종 검색 조건: {}", query);

        return switch (type) {

            case "artist" -> searchArtists(query);

            case "release-group" -> searchAlbums(query);

            case "recording" -> searchSongs(query);

            default -> throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        };
    }


    // 아티스트 검색
    private SearchResponse<ArtistSearchItem> searchArtists(
            String query
    ) {

        MbSearchResponses.ArtistSearch result =
                musicBrainzClient.searchArtists(query);

        Set<String> favoriteArtistIds =
                favoriteLookupService.getFavoriteArtistIds();

        List<MbSearchResponses.Artist> artists =
                result.artists() == null
                        ? List.of()
                        : result.artists();

        // 기존 DB 이미지 일괄 조회
        List<String> artistIds = artists.stream()
                .map(MbSearchResponses.Artist::id)
                .toList();

        Map<String, String> images = new HashMap<>();

        for (Artist artist :
                artistRepository.findAllById(artistIds)) {

            images.put(
                    artist.getArtistId(),
                    artist.getImageUrl()
            );
        }

        List<ArtistSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.Artist data : artists) {

            items.add(new ArtistSearchItem(
                    data.id(),
                    data.name(),
                    images.get(data.id()),
                    favoriteArtistIds.contains(data.id())
            ));
        }

        return new SearchResponse<>(items);
    }


    // 앨범 검색
    private SearchResponse<AlbumSearchItem> searchAlbums(
            String query
    ) {

        MbSearchResponses.ReleaseGroupSearch result =
                musicBrainzClient.searchReleaseGroups(query);

        List<MbSearchResponses.ReleaseGroup> albums =
                result.releaseGroups() == null
                        ? List.of()
                        : result.releaseGroups();

        // 기존 DB 이미지 일괄 조회
        List<String> albumIds = albums.stream()
                .map(MbSearchResponses.ReleaseGroup::id)
                .toList();

        Map<String, String> images = new HashMap<>();

        for (Album album :
                albumRepository.findAllById(albumIds)) {

            images.put(
                    album.getAlbumId(),
                    album.getImageUrl()
            );
        }

        List<AlbumSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.ReleaseGroup data : albums) {

            MbSearchResponses.Artist artist =
                    MusicBrainzUtils.firstArtist(
                            data.artistCredits()
                    );

            String imageUrl = images.get(data.id());

            // DB 이미지가 없으면 앨범 커버 URL 생성
            if (imageUrl == null || imageUrl.isBlank()) {

                imageUrl =
                        musicImageService.getAlbumCover(
                                data.id()
                        );
            }

            items.add(new AlbumSearchItem(
                    data.id(),
                    data.title(),
                    data.firstReleaseDate(),
                    artist == null ? null : artist.id(),
                    artist == null ? null : artist.name(),
                    imageUrl
            ));
        }

        return new SearchResponse<>(items);
    }


    // 곡 검색
    private SearchResponse<SongSearchItem> searchSongs(
            String query
    ) {

        MbSearchResponses.RecordingSearch result =
                musicBrainzClient.searchRecordings(query);

        List<MbSearchResponses.Recording> songs =
                result.recordings() == null
                        ? List.of()
                        : result.recordings();

        // 기존 DB 이미지 일괄 조회
        List<String> songIds = songs.stream()
                .map(MbSearchResponses.Recording::id)
                .toList();

        Map<String, String> images = new HashMap<>();

        for (Song song :
                songRepository.findAllById(songIds)) {

            images.put(
                    song.getSongId(),
                    song.getImageUrl()
            );
        }

        List<SongSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.Recording data : songs) {

            MbSearchResponses.Artist artist =
                    MusicBrainzUtils.firstArtist(
                            data.artistCredits()
                    );

            items.add(new SongSearchItem(
                    data.id(),
                    data.title(),
                    artist == null ? null : artist.id(),
                    artist == null ? null : artist.name(),
                    images.get(data.id())
            ));
        }

        return new SearchResponse<>(items);
    }
}