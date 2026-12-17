package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.music.search.SearchAssistName;
import com.jpoparchive.back.music.search.SearchDataProvider;
import com.jpoparchive.back.music.search.SearchQueryNormalizer;

import com.jpoparchive.back.external.musicbrainz.MusicBrainzClient;
import com.jpoparchive.back.external.musicbrainz.dto.MbSearchResponses;
import com.jpoparchive.back.music.search.LuceneQueryBuilder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


// 세트리스트 곡 매칭
@Service
@RequiredArgsConstructor
public class SetlistSongMatchingService {

    private final SearchDataProvider searchDataProvider;

    private final SearchQueryNormalizer normalizer;

    private final MusicBrainzClient musicBrainzClient;

    private final LuceneQueryBuilder luceneQueryBuilder;

    // 한 번에 검색할 최대 곡 수
    private static final int BATCH_SIZE = 5;

    // 세트리스트 곡명 기반 검색 후보 생성
    public Set<String> resolveTitles(
            String title,
            String artistName
    ) {

        Set<String> titles = new LinkedHashSet<>();


        // 곡명 검증
        if (title == null || title.isBlank()) {

            return titles;
        }


        // 원본 세트리스트 곡명 유지
        addTitle(titles, title);


        // 검색 보조 데이터 조회용 정규화
        String searchName =
                normalizer.normalizeForMatch(title);


        // SONG 유형에서 완전 일치하는 데이터 검색
        List<SearchAssistName> matches =
                searchDataProvider.findExact(
                        "SONG",
                        searchName
                );


        // 아티스트 일치 여부 확인
        for (SearchAssistName match : matches) {

            if (!matchesArtist(
                    artistName,
                    match.relatedArtistName()
            )) {

                continue;
            }


            // 원문 곡명 추가
            addTitle(
                    titles,
                    match.originalName()
            );


            // 한국어 곡명 추가
            addTitle(
                    titles,
                    match.koreanName()
            );


            // 별칭 추가
            addTitle(
                    titles,
                    match.aliasName()
            );
        }

        return titles;
    }


    // 아티스트 이름 비교
    private boolean matchesArtist(
            String artistName,
            String relatedArtistName
    ) {

        if (artistName == null
                || artistName.isBlank()
                || relatedArtistName == null
                || relatedArtistName.isBlank()) {

            return false;
        }

        return normalizer
                .normalizeForMatch(artistName)
                .equals(
                        normalizer.normalizeForMatch(
                                relatedArtistName
                        )
                );
    }


    // 유효한 검색 후보 추가
    private void addTitle(
            Set<String> titles,
            String title
    ) {

        if (title == null || title.isBlank()) {

            return;
        }

        titles.add(
                normalizer.normalize(title)
        );
    }

    // 세트리스트 곡 일괄 매칭
    public Map<String, String> resolveSongs(

            List<String> originalTitles,

            String artistId,

            String artistName

    ) {

        Map<String, String> results =
                new LinkedHashMap<>();


        if (originalTitles == null
                || originalTitles.isEmpty()
                || artistId == null
                || artistId.isBlank()) {

            return results;
        }


        // 중복 곡명 제거
        List<String> titles =
                originalTitles.stream()
                        .filter(Objects::nonNull)
                        .filter(title -> !title.isBlank())
                        .distinct()
                        .toList();


        // 일정한 크기로 나누어 일괄 검색
        for (int i = 0; i < titles.size(); i += BATCH_SIZE) {

            List<String> batch =
                    titles.subList(
                            i,
                            Math.min(
                                    i + BATCH_SIZE,
                                    titles.size()
                            )
                    );


            // 원본 곡명과 검색 후보 연결
            Map<String, Set<String>> candidates =
                    new LinkedHashMap<>();

            Set<String> searchTitles =
                    new LinkedHashSet<>();


            for (String title : batch) {

                Set<String> resolvedTitles =
                        resolveTitles(
                                title,
                                artistName
                        );

                candidates.put(
                        title,
                        resolvedTitles
                );

                searchTitles.addAll(
                        resolvedTitles
                );
            }


            if (searchTitles.isEmpty()) {
                continue;
            }


            // MusicBrainz 일괄 검색
            MbSearchResponses.RecordingSearch response =
                    searchRecordings(
                            searchTitles,
                            artistId
                    );


            // 곡별 Recording MBID 확정
            for (var entry : candidates.entrySet()) {

                MbSearchResponses.RecordingSearch
                        candidateResponse = response;


                // 일괄 검색 결과가 잘린 경우
                // 해당 곡만 개별적으로 재검색
                if (!isComplete(response)) {

                    candidateResponse =
                            searchRecordings(
                                    entry.getValue(),
                                    artistId
                            );
                }


                findRecordingId(
                        candidateResponse,
                        entry.getValue(),
                        artistId

                ).ifPresent(songId ->

                        results.put(
                                entry.getKey(),
                                songId
                        )
                );
            }
        }


        return results;
    }

    // 곡명 후보와 아티스트 MBID 기반 검색
    private MbSearchResponses.RecordingSearch
    searchRecordings(

            Set<String> titles,

            String artistId

    ) {

        String query =
                luceneQueryBuilder
                        .buildRecordingBatchQuery(
                                titles,
                                artistId
                        );


        return musicBrainzClient.searchRecordings(
                query
        );
    }

    // 전체 검색 결과가 반환되었는지 확인
    private boolean isComplete(
            MbSearchResponses.RecordingSearch response
    ) {

        return response != null

                && response.recordings() != null

                && response.count() != null

                && response.count()
                <= response.recordings().size();
    }

    // 곡 제목 및 아티스트 MBID 검증
    private Optional<String> findRecordingId(

            MbSearchResponses.RecordingSearch response,

            Set<String> titles,

            String artistId

    ) {

        if (!isComplete(response)) {

            return Optional.empty();
        }


        List<String> matches =
                response.recordings()
                        .stream()

                        // 곡명 일치 여부
                        .filter(recording ->

                                recording.title() != null

                                        && titles.contains(
                                        normalizer.normalize(
                                                recording.title()
                                        )
                                )
                        )

                        // 아티스트 MBID 일치 여부
                        .filter(recording ->

                                recording.artistCredits() != null

                                        && recording.artistCredits()
                                        .stream()
                                        .anyMatch(credit ->

                                                credit != null

                                                        && credit.artist() != null

                                                        && artistId.equals(
                                                        credit.artist().id()
                                                )
                                        )
                        )

                        .map(MbSearchResponses.Recording::id)

                        .filter(Objects::nonNull)

                        .filter(id -> !id.isBlank())

                        .distinct()

                        .limit(2)

                        .toList();


        // 하나의 Recording과 일치할 때만 확정
        return matches.size() == 1

                ? Optional.of(matches.get(0))

                : Optional.empty();
    }
}