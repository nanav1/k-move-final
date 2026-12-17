package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.concert.entity.ConcertArtist;
import com.jpoparchive.back.concert.repository.ConcertArtistRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;


@Slf4j
@Service
@RequiredArgsConstructor
public class ConcertArtistLinkService {

    private final ConcertArtistRepository repository;

    private final ConcertArtistMatchingService matchingService;


    // 공연의 미연결 아티스트 매칭
    public void linkUnmatchedArtists(
            Integer concertId
    ) {

        List<ConcertArtist> artists =
                repository
                        .findByConcert_ConcertIdAndArtistIdIsNullAndLinkStatus(
                                concertId,
                                "UNLINKED"
                        );


        for (ConcertArtist artist : artists) {

            try {

                Optional<String> artistId =
                        matchingService.resolveArtistId(
                                artist.getArtistName()
                        );

                if (artistId.isEmpty()) {
                    continue;
                }


                int updated =
                        repository.linkArtist(

                                artist.getConcertArtistId(),

                                artistId.get()
                        );


                if (updated > 0) {

                    log.info(
                            "공연 아티스트 연결 완료: {} -> {}",
                            artist.getArtistName(),
                            artistId.get()
                    );
                }

            } catch (RuntimeException e) {

                // 외부 API 실패 시 미연결 상태 유지
                log.warn(
                        "공연 아티스트 연결 실패: {}",
                        artist.getArtistName(),
                        e
                );
            }
        }
    }

    // 기존 미연결 공연 아티스트 일괄 매칭
    public void linkAllUnmatchedArtists() {

        List<Integer> concertIds =
                repository.findUnmatchedConcertIds();


        log.info(
                "기존 공연 아티스트 일괄 매칭 시작: {}건",
                concertIds.size()
        );


        for (Integer concertId : concertIds) {

            linkUnmatchedArtists(concertId);
        }


        log.info(
                "기존 공연 아티스트 일괄 매칭 종료"
        );
    }
}