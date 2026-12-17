package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.repository
        .ExternalConcertImportRepository;

import com.jpoparchive.back.concert.repository
        .ExternalConcertImportRepository.UnmatchedTrack;

import com.jpoparchive.back.music.service.SongService;
import com.jpoparchive.back.music.repository.SongRepository;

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
        Map<String, String> matchedSongs =
                matchingService.resolveSongs(

                        titles,

                        artistId,

                        artistName
                );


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
}