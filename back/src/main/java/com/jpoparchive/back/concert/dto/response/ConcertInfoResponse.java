package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDate;
import java.util.List;

// 공연 기본 정보 공통 응답
public record ConcertInfoResponse(

        Integer concertId,
        String concertKey,
        String title,

        List<ConcertArtistResponse> artists,

        String venue,
        String imageUrl,
        String status,

        String source,
        String sourceUrl,

        LocalDate startDate,
        LocalDate endDate,

        // 외부 공연 정보
        String setlistId,
        String city,
        String countryCode,
        String country

) {}