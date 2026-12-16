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
import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.jpoparchive.back.music.search.SearchCandidate;

import com.jpoparchive.back.music.search.SearchKeywordExpander;
import java.util.Set;

import com.jpoparchive.back.music.util.MusicBrainzUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MusicSearchService {

    private final MusicBrainzClient musicBrainzClient;
    private final LuceneQueryBuilder luceneQueryBuilder;
    private final SearchKeywordExpander searchKeywordExpander;
    private final FavoriteLookupService favoriteLookupService;

    // 검색 요청 처리
    public SearchResponse<?> search(SearchRequest request) {

        String type = request.type();

        if (type == null || request.query() == null || request.query().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        if (!List.of("artist", "release-group", "recording").contains(type)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        Set<SearchCandidate> keywords = searchKeywordExpander.expand(type, request.query());
        String query = luceneQueryBuilder.build(type, keywords);

        log.info("최종 검색 조건: {}", query);

        return switch (type) {
            case "artist" -> searchArtists(query);
            case "release-group" -> searchAlbums(query);
            case "recording" -> searchSongs(query);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST);
        };
    }

    // 아티스트 검색
    private SearchResponse<ArtistSearchItem> searchArtists(String query) {

        MbSearchResponses.ArtistSearch result =
                musicBrainzClient.searchArtists(query);

        Set<String> favoriteArtistIds =
                favoriteLookupService.getFavoriteArtistIds();

        List<ArtistSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.Artist data : result.artists()) {

            items.add(new ArtistSearchItem(
                    data.id(),
                    data.name(),
                    null,
                    favoriteArtistIds.contains(data.id())
            ));
        }

        return new SearchResponse<>(items);
    }

    // 앨범 검색
    private SearchResponse<AlbumSearchItem> searchAlbums(String query) {

        MbSearchResponses.ReleaseGroupSearch result = musicBrainzClient.searchReleaseGroups(query);
        List<AlbumSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.ReleaseGroup data : result.releaseGroups()) {
            MbSearchResponses.Artist artist =
                    MusicBrainzUtils.firstArtist(data.artistCredits());

            items.add(new AlbumSearchItem(
                    data.id(),
                    data.title(),
                    data.firstReleaseDate(),
                    artist == null ? null : artist.id(),
                    artist == null ? null : artist.name(),
                    null
            ));
        }

        return new SearchResponse<>(items);
    }

    // 곡 검색
    private SearchResponse<SongSearchItem> searchSongs(String query) {

        MbSearchResponses.RecordingSearch result = musicBrainzClient.searchRecordings(query);
        List<SongSearchItem> items = new ArrayList<>();

        for (MbSearchResponses.Recording data : result.recordings()) {
            MbSearchResponses.Artist artist =
                    MusicBrainzUtils.firstArtist(data.artistCredits());

            items.add(new SongSearchItem(
                    data.id(),
                    data.title(),
                    artist == null ? null : artist.id(),
                    artist == null ? null : artist.name()
            ));
        }

        return new SearchResponse<>(items);
    }

}