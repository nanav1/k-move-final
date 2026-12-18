package com.jpoparchive.back.concert.dto.response;

import java.util.List;

public record HomeSummaryResponse(
        List<HomeTicketResponse> tickets,
        List<HomeConcertResponse> concerts,
        List<HomeReviewResponse> reviews
) {
}