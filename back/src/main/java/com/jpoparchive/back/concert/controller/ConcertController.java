package com.jpoparchive.back.concert.controller;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.concert.dto.ConcertDetailResponse;
import com.jpoparchive.back.concert.dto.ConcertListResponse;
import com.jpoparchive.back.concert.service.ConcertService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ConcertController {

    private final ConcertService concertService;

    private static final Set<String> PERIODS =
            Set.of("upcoming", "past");

    // 아티스트별 공연 목록 조회
    @GetMapping("/artists/{artistId}/concerts")
    public ApiResponse<ConcertListResponse> getArtistConcerts(
            @PathVariable String artistId,
            @RequestParam(defaultValue = "past") String period,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "1") int page
    ) {
        if (!PERIODS.contains(period)
                || limit < 1
                || limit > 20
                || page < 1) {

            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        // 예정 공연은 내부 DB에서 조회
        if ("upcoming".equals(period)) {
            return ApiResponse.success(
                    concertService.getDomesticArtistConcerts(
                            artistId,
                            true,
                            page,
                            limit
                    )
            );
        }



        return ApiResponse.success(
                concertService.getArtistConcerts(
                        artistId, page, limit
                )
        );
    }

    // 외부 공연 상세 조회
    @GetMapping("/concerts/external/{setlistId}")
    public ApiResponse<ConcertDetailResponse> getExternalConcertDetail(
            @PathVariable String setlistId
    ) {
        return ApiResponse.success(
                concertService.getExternalConcertDetail(setlistId)
        );
    }

    // 국내 DB 공연 상세 조회
    @GetMapping("/concerts/{concertId}")
    public ApiResponse<ConcertDetailResponse> getConcertDetail(
            @PathVariable Long concertId
    ) {
        if (concertId <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        return ApiResponse.success(
                concertService.getDomesticConcertDetail(concertId)
        );
    }

}