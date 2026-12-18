package com.jpoparchive.back.concert.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import com.jpoparchive.back.concert.client.SetlistClient;
import com.jpoparchive.back.concert.dto.ConcertResponse;
import com.jpoparchive.back.concert.dto.SetlistResponse;
import com.jpoparchive.back.concert.dto.ExternalConcertImportResponse;
import com.jpoparchive.back.concert.repository.ExternalConcertImportRepository;

import com.jpoparchive.back.music.service.ArtistService;

import lombok.RequiredArgsConstructor;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import lombok.extern.slf4j.Slf4j;
import java.util.Optional;


// 외부 공연 데이터 확보 및 DB 등록
@Slf4j
@Service
@RequiredArgsConstructor
public class ExternalConcertImportService {

    private final SetlistClient setlistClient;
    private final SetlistService setlistService;
    private final ArtistService artistService;

    private final ExternalConcertImportRepository repository;

    private final TransactionTemplate transactionTemplate;

    private final SetlistSongLinkService setlistSongLinkService;

    // 동일 세트리스트의 중복 매칭 요청 방지
    private final Set<String> pendingSetlists = ConcurrentHashMap.newKeySet();

    // 외부 공연 DB 등록
    private ExternalConcertImportResponse importConcertData(
            String setlistId
    ) {

        // 외부 공연 식별자 검증
        if (setlistId == null
                || setlistId.isBlank()
                || setlistId.length() > 100) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        // 1. 기존 DB 등록 여부 확인
        Optional<ExternalConcertImportResponse> existing =
                repository.findImportedConcert(setlistId);

        if (existing.isPresent()) {
            return existing.get();
        }


        // 2. 외부 공연 정보 확보
        SetlistResponse.Setlist setlist =
                setlistClient.getSetlist(setlistId);


        // 외부 데이터 검증
        if (setlist == null
                || !setlistId.equals(setlist.id())
                || setlist.artist() == null
                || setlist.artist().mbid() == null
                || setlist.artist().mbid().isBlank()
                || setlist.eventDate() == null
                || setlist.versionId() == null
                || setlist.url() == null
                || setlist.url().isBlank()) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        // 3. 공연 응답 DTO 변환
        ConcertResponse concert =
                setlistService.toConcert(setlist);


        // 종료된 공연만 후기 작성 허용
        if (!"ENDED".equals(concert.status())) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }


        // 4. 아티스트 정보 확보
        artistService.ensureArtist(
                concert.artistId()
        );


        // 투어명
        String tourName =
                setlist.tour() == null
                        ? null
                        : setlist.tour().name();


        // 외부 공연장 식별자
        String externalVenueId =
                setlist.venue() == null
                        ? null
                        : setlist.venue().id();


        // 5. 공연 데이터 저장 트랜잭션
        try {

            return transactionTemplate.execute(status -> {

                // 동시 등록 방지를 위한 재확인
                Optional<ExternalConcertImportResponse>
                        imported =
                        repository.findImportedConcert(
                                setlistId
                        );

                if (imported.isPresent()) {
                    return imported.get();
                }


                // 공연 저장
                Integer concertId =
                        repository.insertConcert(
                                concert,
                                tourName
                        );


                // 공연 회차 저장
                Integer sessionId =
                        repository.insertSession(
                                concertId,
                                concert,
                                externalVenueId
                        );


                // 공연 아티스트 연결
                repository.insertConcertArtist(
                        concertId,
                        concert.artistId(),
                        concert.artistName()
                );


                // 공연 출처 저장
                repository.insertConcertSource(
                        concertId,
                        setlistId,
                        setlist.url()
                );


                // 세트리스트 저장
                repository.insertSetlist(
                        sessionId,
                        setlist
                );


                // 세트리스트 개별 곡 저장
                repository.insertSetlistTracks(
                        setlist
                );


                // 등록된 공연 식별자 반환
                return new ExternalConcertImportResponse(
                        concertId,
                        sessionId,
                        setlistId
                );
            });

        } catch (DuplicateKeyException e) {

            // 다른 요청에서 동일 공연을 먼저 등록한 경우
            // 현재 트랜잭션 롤백 이후 기존 데이터 재조회
            return repository
                    .findImportedConcert(setlistId)
                    .orElseThrow(() -> e);
        }
    }


    // 외부 공연 DB 등록 및 비동기 곡 매칭
    public ExternalConcertImportResponse importConcert(
            String setlistId
    ) {
        // 공연 및 세트리스트 원본 저장
        ExternalConcertImportResponse result =
                importConcertData(setlistId);

        String importedSetlistId = result.setlistId();

        // 이미 매칭 중인 공연의 중복 요청 방지
        if (pendingSetlists.add(importedSetlistId)) {

            try {

                setlistSongLinkService
                        .linkUnmatchedTracksAsync(importedSetlistId)
                        .whenComplete((unused, error) -> {

                            pendingSetlists.remove(importedSetlistId);

                            if (error != null) {
                                log.warn(
                                        "세트리스트 곡 매칭 실패: {}",
                                        importedSetlistId,
                                        error
                                );
                            }
                        });

            } catch (RuntimeException e) {

                pendingSetlists.remove(importedSetlistId);

                log.warn(
                        "세트리스트 매칭 요청 실패: {}",
                        importedSetlistId,
                        e
                );
            }
        }

        // 곡 매칭 완료를 기다리지 않고 반환
        return result;
    }
}