package com.jpoparchive.back.concert.dto.response;

import java.util.List;

public record ConcertListResponse(
        List<ConcertEventResponse> items
) {
}