package com.jpoparchive.back.concert.dto;

import java.util.List;

// 공연 목록
public record ConcertListResponse(
        List<ConcertResponse> items,
        int page,
        int total,
        boolean hasMore
) {}