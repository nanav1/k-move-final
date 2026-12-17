package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.concert.dto.ConcertSetlistResponse;
import com.jpoparchive.back.concert.dto.SetlistSongResponse;
import com.jpoparchive.back.concert.repository.StoredConcertRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


// DB 공연 세트리스트 조회 Service
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StoredConcertService {

    private final StoredConcertRepository repository;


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