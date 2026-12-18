package com.jpoparchive.back.concert.controller;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.concert.dto.response.ConcertDetailResponse;
import com.jpoparchive.back.concert.dto.response.ConcertListResponse;
import com.jpoparchive.back.concert.service.ConcertQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import com.jpoparchive.back.member.security.MemberPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/concerts")
public class ConcertController {

    private final ConcertQueryService concertQueryService;

    // 공연 및 예매 일정 조회
    @GetMapping
    public ApiResponse<ConcertListResponse> getConcertList(
            @AuthenticationPrincipal MemberPrincipal principal,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {

        boolean hasMonth = year != null || month != null;
        boolean hasRange = startDate != null || endDate != null;

        // 월 조회와 기간 조회를 동시에 요청할 수 없음
        if (hasMonth && hasRange) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        if (hasMonth) {

            if (year == null || month == null
                    || year < 1 || year > 9998
                    || month < 1 || month > 12) {

                throw new BusinessException(ErrorCode.BAD_REQUEST);
            }

            YearMonth yearMonth = YearMonth.of(year, month);

            startDate = yearMonth.atDay(1);
            endDate = yearMonth.plusMonths(1).atDay(1);

        } else if (hasRange) {

            if (startDate == null || endDate == null
                    || !startDate.isBefore(endDate)
                    || ChronoUnit.DAYS.between(startDate, endDate) > 62) {

                throw new BusinessException(ErrorCode.BAD_REQUEST);
            }

        } else {

            // 조회 조건이 없으면 현재 월 조회
            YearMonth currentMonth =
                    YearMonth.now(ZoneId.of("Asia/Seoul"));

            startDate = currentMonth.atDay(1);
            endDate = currentMonth.plusMonths(1).atDay(1);
        }

        Long memberId = principal == null ? null : principal.id();

        return ApiResponse.success(
                concertQueryService.getConcertList(
                        startDate,
                        endDate,
                        principal == null ? null : principal.id()
                )
        );
    }

    // 공연 상세 조회
    @GetMapping("/{concertId:[0-9]+}")
    public ApiResponse<ConcertDetailResponse> getConcertDetail(
            @PathVariable Integer concertId
    ) {

        return ApiResponse.success(
                concertQueryService.getConcertDetail(concertId)
        );
    }
}