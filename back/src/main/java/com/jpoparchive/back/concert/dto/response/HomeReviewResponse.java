package com.jpoparchive.back.concert.dto.response;

import java.time.LocalDateTime;

public record HomeReviewResponse(
        Integer reviewId,
        String title,
        String artistName,
        String artistImageUrl,
        LocalDateTime createdAt
) {}