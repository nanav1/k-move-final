package com.jpoparchive.back.concert.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class ConcertStatusResolver {

    private static final ZoneId KST =
            ZoneId.of("Asia/Seoul");

    // 공연 상태 판별
    public static String resolveConcert(
            String status,
            LocalDate startDate,
            LocalDate endDate
    ) {

        // 확인된 연기 및 취소 상태 우선 적용
        if ("POSTPONED".equals(status)) {
            return "POSTPONED";
        }

        if ("CANCELED".equals(status)
                || "CANCELLED".equals(status)) {
            return "CANCELED";
        }

        if ("ENDED".equals(status)) {
            return "ENDED";
        }

        LocalDate today = LocalDate.now(KST);

        if (endDate != null && today.isAfter(endDate)) {
            return "ENDED";
        }

        if (startDate != null && today.isBefore(startDate)) {
            return "UPCOMING";
        }

        return "UNKNOWN";
    }

    // 예매 상태 판별
    public static String resolveTicket(
            String status,
            LocalDateTime startAt,
            LocalDateTime endAt
    ) {

        if ("CANCELED".equals(status)
                || "CANCELLED".equals(status)) {
            return "CANCELLED";
        }

        if ("ENDED".equals(status)) {
            return "ENDED";
        }

        LocalDateTime now = LocalDateTime.now(KST);

        if (endAt != null && !now.isBefore(endAt)) {
            return "ENDED";
        }

        if (startAt != null && now.isBefore(startAt)) {
            return "UPCOMING";
        }

        if (startAt != null && endAt != null) {
            return "ONGOING";
        }

        return "UNKNOWN";
    }
}