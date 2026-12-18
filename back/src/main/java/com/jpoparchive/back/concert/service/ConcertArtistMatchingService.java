package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.music.entity.Artist;
import com.jpoparchive.back.music.repository.ArtistRepository;
import com.jpoparchive.back.music.search.SearchQueryNormalizer;
import com.jpoparchive.back.music.search.LuceneQueryBuilder;
import com.jpoparchive.back.music.service.ArtistService;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Objects;


// 공연 아티스트 MBID 매칭
@Service
@RequiredArgsConstructor
public class ConcertArtistMatchingService {

    private final ArtistRepository artistRepository;

    private final SearchQueryNormalizer normalizer;

    private final LuceneQueryBuilder luceneQueryBuilder;

    private final MusicBrainzClient musicBrainzClient;

    private final ArtistService artistService;


    // 내부 DB 아티스트 매칭
    public Optional<String> findArtistId(
            String artistName
    ) {

        List<String> matches =
                findLocalArtistIds(artistName);

        return matches.size() == 1
                ? Optional.of(matches.get(0))
                : Optional.empty();
    }


    // 내부 DB 아티스트 후보 조회
    private List<String> findLocalArtistIds(
            String artistName
    ) {

        if (artistName == null || artistName.isBlank()) {
            return List.of();
        }

        String normalizedName =
                normalizer.normalize(artistName);

        return artistRepository.findAll()
                .stream()
                .filter(artist ->
                        matchesName(
                                artist,
                                normalizedName
                        )
                )
                .map(Artist::getArtistId)
                .distinct()
                .limit(2)
                .toList();
    }


    // 내부 DB 및 MusicBrainz 아티스트 검색
    public Optional<String> resolveArtistId(
            String artistName
    ) {

        if (artistName == null || artistName.isBlank()) {
            return Optional.empty();
        }


        // 1. 내부 DB 우선 조회
        List<String> localMatches =
                findLocalArtistIds(artistName);

        if (localMatches.size() == 1) {

            return Optional.of(
                    localMatches.get(0)
            );
        }


        // 동명이인인 경우 자동 연결하지 않음
        if (localMatches.size() > 1) {
            return Optional.empty();
        }


        // 2. MusicBrainz 검색 쿼리 생성
        String normalizedName =
                normalizer.normalize(artistName);

        String query =
                luceneQueryBuilder.build(
                        "artist",
                        normalizedName
                );


        // 3. 외부 API 조회
        MbSearchResponses.ArtistSearch response =
                musicBrainzClient.searchArtists(query);

        if (response == null
                || response.artists() == null
                || response.artists().isEmpty()) {

            return Optional.empty();
        }


        // 전체 후보를 확인할 수 없는 경우 자동 매칭하지 않음
        if (response.count() == null
                || response.count()
                > response.artists().size()) {

            return Optional.empty();
        }


        // 4. 공식 이름 또는 별칭 완전 일치 검사
        List<String> candidates =
                response.artists()
                        .stream()
                        .filter(artist ->
                                matchesExternalName(
                                        artist,
                                        normalizedName
                                )
                        )
                        .map(MbSearchResponses.Artist::id)
                        .filter(Objects::nonNull)
                        .filter(id -> !id.isBlank())
                        .distinct()
                        .limit(2)
                        .toList();


        // 후보가 하나일 경우에만 연결
        if (candidates.size() != 1) {
            return Optional.empty();
        }


        String artistId = candidates.get(0);


        // 5. 아티스트 상세 정보 확보 및 DB 저장
        artistService.ensureArtist(artistId);


        return Optional.of(artistId);
    }


    // 내부 DB 아티스트 이름 비교
    private boolean matchesName(
            Artist artist,
            String normalizedName
    ) {

        if (matches(
                artist.getName(),
                normalizedName
        )) {
            return true;
        }

        if (matches(
                artist.getKoreanName(),
                normalizedName
        )) {
            return true;
        }

        return artist.getAliases() != null

                && artist.getAliases()
                .stream()
                .anyMatch(alias ->
                        matches(
                                alias,
                                normalizedName
                        )
                );
    }


    // MusicBrainz 검색 결과 이름 비교
    private boolean matchesExternalName(
            MbSearchResponses.Artist artist,
            String normalizedName
    ) {

        if (matches(
                artist.name(),
                normalizedName
        )) {
            return true;
        }

        return artist.aliases() != null

                && artist.aliases()
                .stream()
                .filter(Objects::nonNull)
                .anyMatch(alias ->
                        matches(
                                alias.name(),
                                normalizedName
                        )
                );
    }


    // 정규화된 문자열 완전 일치 검사
    private boolean matches(
            String name,
            String normalizedName
    ) {

        return name != null

                && !name.isBlank()

                && normalizer.normalize(name)
                .equals(normalizedName);
    }
}