package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.repository
        .ExternalConcertImportRepository;

import com.jpoparchive.back.concert.repository
        .ExternalConcertImportRepository.UnmatchedTrack;

import com.jpoparchive.back.music.service.SongService;
import com.jpoparchive.back.music.repository.SongRepository;

import org.springframework.scheduling.annotation.Async;
import java.util.concurrent.CompletableFuture;

import com.jpoparchive.back.music.search.SearchQueryNormalizer;

import java.util.HashMap;
import java.util.LinkedHashMap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


// 세트리스트 곡 Recording MBID 연결
@Slf4j
@Service
@RequiredArgsConstructor
public class SetlistSongLinkService {

    private final ExternalConcertImportRepository repository;

    private final SetlistSongMatchingService matchingService;

    private final SongService songService;

    private final SongRepository songRepository;

    private final SearchQueryNormalizer normalizer;

    // 미연결 세트리스트 곡 매칭
    public void linkUnmatchedTracks(
            String setlistId
    ) {

        // 1. 미연결 곡 조회
        List<UnmatchedTrack> tracks =
                repository.findUnmatchedTracks(
                        setlistId
                );


        if (tracks.isEmpty()) {
            return;
        }


        // 2. 공연 아티스트 정보
        String artistId =
                tracks.get(0).artistId();

        String artistName =
                tracks.get(0).artistName();


        // 3. 세트리스트 원본 곡명 추출
        List<String> titles =
                tracks.stream()
                        .map(UnmatchedTrack::title)
                        .distinct()
                        .toList();


        // 4. MusicBrainz Recording MBID 매칭
                // 1. 기존 DB 매칭 결과 확보
                Map<String, String> matchedSongs =
                        resolveStoredSongs(titles, artistId);

                // 2. DB에 연결 정보가 없는 곡만 추출
                List<String> unresolvedTitles = titles.stream()
                        .filter(title -> !matchedSongs.containsKey(title))
                        .toList();

                log.info(
                        "세트리스트 매칭: 전체={}, DB 재사용={}, 외부 검색 대상={}",
                        titles.size(),
                        matchedSongs.size(),
                        unresolvedTitles.size()
                );

                // 3. 미연결 곡만 MusicBrainz 검색
                if (!unresolvedTitles.isEmpty()) {

                    try {
                        matchedSongs.putAll(
                                matchingService.resolveSongs(
                                        unresolvedTitles,
                                        artistId,
                                        artistName
                                )
                        );

                    } catch (RuntimeException e) {

                        log.warn("외부 곡 매칭 실패: {}", artistId, e);
                    }
                }


        // 동일 곡의 중복 상세 조회 방지
        Set<String> savedSongs =
                new HashSet<>();


        // 5. 매칭된 곡 DB 저장 및 연결
        for (UnmatchedTrack track : tracks) {

            String songId =
                    matchedSongs.get(
                            track.title()
                    );


            if (songId == null) {
                continue;
            }


            try {

                // songs 테이블에 곡 정보 확보
                if (!savedSongs.contains(songId)) {

                    if (!songRepository.existsById(
                            songId
                    )) {

                        songService.ensureSong(
                                songId
                        );
                    }

                    savedSongs.add(songId);
                }


                // 세트리스트 곡과 Recording 연결
                int updated =
                        repository.linkSetlistTrack(

                                track.trackId(),

                                songId,

                                artistId
                        );


                if (updated > 0) {

                    log.info(
                            "세트리스트 곡 연결: {} -> {}",
                            track.title(),
                            songId
                    );
                }

            } catch (RuntimeException e) {

                log.warn(
                        "세트리스트 곡 연결 실패: {}",
                        track.title(),
                        e
                );
            }
        }
    }

    // 기존 세트리스트 미연결 곡 일괄 매칭
    public void linkAllUnmatchedTracks() {

        List<String> setlistIds =
                repository.findUnmatchedSetlistIds();


        log.info(
                "세트리스트 일괄 매칭 시작: {}건",
                setlistIds.size()
        );


        int successCount = 0;

        int failCount = 0;


        for (String setlistId : setlistIds) {

            try {

                linkUnmatchedTracks(setlistId);

                successCount++;

            } catch (RuntimeException e) {

                failCount++;

                log.warn(
                        "세트리스트 일괄 매칭 실패: {}",
                        setlistId,
                        e
                );
            }
        }


        log.info(
                "세트리스트 일괄 매칭 종료: 전체={}, 처리 완료={}, 실패={}",
                setlistIds.size(),
                successCount,
                failCount
        );
    }

    // 백그라운드 세트리스트 곡 매칭
    @Async("setlistMatchingExecutor")
    public CompletableFuture<Void> linkUnmatchedTracksAsync(
            String setlistId
    ) {
        linkUnmatchedTracks(setlistId);

        return CompletableFuture.completedFuture(null);
    }

    // 기존 매칭 결과 재사용
    public Map<String, String> resolveStoredSongs(
            List<String> titles,
            String artistId
    ) {
        Map<String, Set<String>> index = new HashMap<>();

        for (var track : repository.findLinkedTracks(artistId)) {

            if (track.title() == null || track.title().isBlank()) {
                continue;
            }

            String key = normalizer.normalize(track.title());

            index.computeIfAbsent(
                    key,
                    ignored -> new HashSet<>()
            ).add(track.songId());
        }

        Map<String, String> results = new LinkedHashMap<>();

        for (String title : titles) {

            if (title == null || title.isBlank()) {
                continue;
            }

            Set<String> candidates = index.getOrDefault(
                    normalizer.normalize(title),
                    Set.of()
            );

            // 기존 연결 결과가 하나로 일치하는 경우만 재사용
            if (candidates.size() == 1) {

                results.put(
                        title,
                        candidates.iterator().next()
                );
            }
        }

        return results;
    }

    // 개별 곡 MBID 조회 (DB 저장 없이)
    public String resolveSong(
            String title,
            String artistId,
            String artistName
    ) {

        List<String> titles = List.of(title);

        String storedSongId =
                resolveStoredSongs(titles, artistId)
                        .get(title);

        if (storedSongId != null) {
            return storedSongId;
        }

        return matchingService.resolveSongs(
                titles,
                artistId,
                artistName
        ).get(title);
    }
}