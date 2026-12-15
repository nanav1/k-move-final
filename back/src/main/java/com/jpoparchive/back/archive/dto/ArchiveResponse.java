package com.jpoparchive.back.archive.dto;

import com.jpoparchive.back.review.entity.ReviewType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record ArchiveResponse() {

    // 개인 활동 통계
    public record Stats(

            Long favoriteCount,

            Long recordCount,

            Long upcomingCount,

            Long attendedCount,

            boolean partial

    ) {}


    // 개인 기록
    public record RecordItem(

            Integer reviewId,

            ReviewType type,

            String title,

            String targetName,

            String imageUrl,

            List<String> artistNames,

            Integer concertId,

            String albumId,

            String songId,

            List<LocalDate> attendedDates,

            boolean isPublic,

            LocalDateTime createdAt,

            LocalDateTime updatedAt

    ) {}


    // 개인 기록 목록
    public record Records(

            List<RecordItem> items,

            int totalCount,

            boolean partial

    ) {}


    // 예정 공연
    public record UpcomingConcert(

            Integer concertId,

            Integer sessionId,

            String title,

            String artistName,

            String artistImageUrl,

            LocalDate concertDate,

            LocalTime startTime,

            String venue

    ) {}


    // 예정 예매
    public record UpcomingTicket(

            Integer ticketSaleId,

            Integer concertId,

            Integer sessionId,

            String title,

            String artistName,

            String artistImageUrl,

            String saleType,

            LocalDateTime startAt,

            String saleUrl

    ) {}


    // 예정 일정 목록
    public record Upcoming(

            List<UpcomingConcert> concerts,

            List<UpcomingTicket> tickets,

            boolean partial

    ) {}
}