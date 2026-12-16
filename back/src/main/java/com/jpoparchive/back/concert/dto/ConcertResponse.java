package com.jpoparchive.back.concert.dto;

import java.time.LocalDate;
import java.util.List;

// 공연 목록, 공연 기본 정보
public record ConcertResponse(
        Long concertId,
        String setlistId,
        String title,
        String artistId,
        String artistName,
        LocalDate concertDate,
        String venue,
        String city,
        String countryCode,
        String country,
        String imageUrl,
        String artistImageUrl,
        String sourceUrl,
        String status,
        List<ArtistSummary> artists
) {
    public record ArtistSummary(
            String artistId,
            String name
    ) {}
}