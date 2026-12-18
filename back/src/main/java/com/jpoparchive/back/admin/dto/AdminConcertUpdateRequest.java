package com.jpoparchive.back.admin.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;

public record AdminConcertUpdateRequest(
        @NotBlank @Pattern(regexp = "[a-f0-9]{64}") String editVersion,
        @NotNull @Valid ConcertInfo concert,
        @NotNull Boolean autoUpdate,
        @NotNull List<@NotNull @Valid Session> sessions,
        @NotNull List<@NotNull @Valid Ticket> ticketSchedules,
        @NotNull List<@NotNull @Positive Integer> removedConcertArtistIds,
        @NotNull List<@NotNull @Positive Integer> removedSessionIds,
        @NotNull List<@NotNull @Positive Integer> removedTicketScheduleIds
) {
    public record ConcertInfo(
            @NotBlank @Size(max = 255) String title,
            @Size(max = 255) String subtitle,
            @Size(max = 255) String tourName,
            LocalDate startDate, LocalDate endDate,
            @Size(max = 255) String venue,
            @Size(max = 100) String region,
            @Size(max = 500) String address,
            @Size(max = 255) String organizer,
            @Size(max = 2000) String imageUrl,
            @NotNull @Pattern(regexp = "UPCOMING|ONGOING|ENDED|POSTPONED|CANCELED|UNKNOWN")
            String status,
            @NotNull List<@NotNull @Valid Artist> artists
    ) {}

    public record Artist(
            @Positive Integer concertArtistId,
            @Pattern(regexp = "(?i)[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}") String artistId,
            @NotBlank @Size(max = 255) String name
    ) {}

    public record Session(
            @Positive Integer sessionId, @Size(max = 100) String clientKey,
            @NotNull LocalDate concertDate, LocalTime startTime, OffsetDateTime endAt,
            @Size(max = 255) String venue, @Size(max = 100) String region,
            @NotNull @Pattern(regexp = "UPCOMING|ONGOING|ENDED|POSTPONED|CANCELED|UNKNOWN")
            String status
    ) {}

    public record Ticket(
            @Positive Integer ticketScheduleId, @Positive Integer sessionId,
            @Size(max = 100) String sessionKey,
            @Pattern(regexp = "PRESALE|GENERAL|OTHER") String ticketType,
            OffsetDateTime startAt, OffsetDateTime endAt,
            @Size(max = 100) String provider, @Size(max = 2000) String ticketUrl,
            @Size(max = 10000) String conditions,
            @NotNull @Pattern(regexp = "UPCOMING|ONGOING|ENDED|CANCELED|UNKNOWN") String status,
            @NotNull List<@NotNull @Valid Price> prices
    ) {}

    public record Price(
            @NotBlank @Size(max = 255) String seatType,
            @NotNull @PositiveOrZero Integer price,
            @NotNull @Pattern(regexp = "KRW") String currency
    ) {}

    public record Result(Integer concertId) {}
}