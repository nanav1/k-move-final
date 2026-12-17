package com.jpoparchive.back.concert.controller;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.concert.dto.ConcertDetailResponse;
import com.jpoparchive.back.concert.dto.ConcertListResponse;
import com.jpoparchive.back.concert.service.SetlistService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

import java.util.Locale;

import com.jpoparchive.back.concert.dto.ExternalConcertImportResponse;
import com.jpoparchive.back.concert.service.ExternalConcertImportService;

import com.jpoparchive.back.member.security.MemberPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.jpoparchive.back.concert.service.StoredConcertService;

import com.jpoparchive.back.concert.dto.ConcertSetlistResponse;


@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class SetlistController {

    private final SetlistService setlistService;
    private final ExternalConcertImportService externalConcertImportService;
    private final StoredConcertService storedConcertService;

    private static final Set<String> PERIODS =
            Set.of("upcoming", "past");

    // 아티스트별 외부 공연 목록 조회
    @GetMapping("/artists/{artistId}/concerts")
    public ApiResponse<ConcertListResponse> getArtistConcerts(
            @PathVariable String artistId,
            @RequestParam(defaultValue = "past") String period,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(required = false) String countryCode
    ) {

        // 국가 코드 정규화
        String country = countryCode == null
                ? null
                : countryCode.strip().toUpperCase(Locale.ROOT);

        if (country != null && country.isBlank()) {
            country = null;
        }

        // 조회 조건 검증
        if (!PERIODS.contains(period)
                || limit < 1
                || limit > 20
                || page < 1
                || (country != null
                && !country.matches("[A-Z]{2}"))) {

            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        // TODO 국내 예정 공연 DB 조회 연동 해야함
        if ("upcoming".equals(period)) {
            return ApiResponse.success(
                    new ConcertListResponse(
                            List.of(),
                            page,
                            0,
                            false
                    )
            );
        }

        return ApiResponse.success(
                setlistService.getArtistConcerts(
                        artistId,
                        page,
                        limit,
                        country
                )
        );
    }

    // 외부 공연 상세 및 세트리스트 조회
    @GetMapping("/concerts/external/{setlistId}")
    public ApiResponse<ConcertDetailResponse> getExternalConcertDetail(
            @PathVariable String setlistId
    ) {
        return ApiResponse.success(
                setlistService.getExternalConcertDetail(setlistId)
        );
    }

    // 외부 공연 DB 등록
    @PostMapping("/concerts/external/{setlistId}/import")
    public ApiResponse<ExternalConcertImportResponse> importExternalConcert(

            @AuthenticationPrincipal MemberPrincipal principal,

            @PathVariable String setlistId
    ) {

        // 로그인 회원 확인
        if (principal == null) {

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return ApiResponse.success(
                externalConcertImportService.importConcert(
                        setlistId
                )
        );
    }

    // DB 공연 상세 조회
    @GetMapping("/concerts/{concertId:[0-9]+}")
    public ApiResponse<ConcertDetailResponse> getConcertDetail(
            @PathVariable Long concertId
    ) {

        return ApiResponse.success(
                storedConcertService.getConcertDetail(
                        concertId
                )
        );
    }

    // DB 공연 회차별 세트리스트 조회
    @GetMapping(
            "/concerts/{concertId:[0-9]+}"
                    + "/sessions/{sessionId:[0-9]+}/setlist"
    )
    public ApiResponse<ConcertSetlistResponse> getSessionSetlist(

            @PathVariable Long concertId,

            @PathVariable Long sessionId
    ) {

        return ApiResponse.success(
                storedConcertService.getSessionSetlist(
                        concertId,
                        sessionId
                )
        );
    }
}