package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.concert.dto.*;
import com.jpoparchive.back.concert.repository.StoredConcertRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


// DB 공연 정보 조회 Service
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoredConcertService {

    private final StoredConcertRepository repository;


    // DB 공연 상세 조회
    public ConcertDetailResponse getConcertDetail(
            Long concertId
    ) {

        // 공연 기본 정보 조회
        StoredConcertRepository.ConcertInfo info =
                repository.findConcert(concertId)
                        .orElseThrow(() ->
                                new BusinessException(
                                        ErrorCode.NOT_FOUND
                                )
                        );


        // 참여 아티스트 조회
        List<ConcertResponse.ArtistSummary> artists =
                repository.findArtists(concertId);


        // 대표 아티스트
        ConcertResponse.ArtistSummary mainArtist =
                artists.isEmpty()
                        ? null
                        : artists.get(0);


        // 공연 회차 조회
        List<ConcertSessionResponse> sessions =
                repository.findSessions(concertId);


        // 공연 응답 DTO 생성
        ConcertResponse concert =
                new ConcertResponse(

                        info.concertId(),
                        info.setlistId(),
                        info.title(),

                        mainArtist == null
                                ? null
                                : mainArtist.artistId(),

                        mainArtist == null
                                ? null
                                : mainArtist.name(),

                        info.concertDate(),
                        info.venue(),
                        info.city(),
                        info.countryCode(),

                        null,

                        info.imageUrl(),

                        null,

                        info.sourceUrl(),
                        info.status(),
                        artists
                );


        // 공연 상세 응답 반환
        return new ConcertDetailResponse(

                concert,
                sessions,

                // 회차별 세트리스트는 별도 API 조회
                null,

                // 예매 일정
                List.of(),

                // 티켓 가격
                List.of(),

                // 출처 목록
                List.of()
        );
    }

    // 공연 회차별 세트리스트 조회
    public ConcertSetlistResponse getSessionSetlist(
            Long concertId,
            Long sessionId
    ) {

        // 공연과 회차 관계 검증
        if (!repository.existsSession(
                concertId,
                sessionId
        )) {

            throw new BusinessException(
                    ErrorCode.NOT_FOUND
            );
        }


        // 회차별 세트리스트 조회
        List<SetlistSongResponse> tracks =
                repository.findSetlistTracks(
                        sessionId
                );


        return new ConcertSetlistResponse(

                sessionId,

                null,

                tracks.isEmpty()
                        ? "NOT_FOUND"
                        : "AVAILABLE",

                tracks
        );
    }
}