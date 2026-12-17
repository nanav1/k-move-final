package com.jpoparchive.back.concert.dto;

import java.util.List;

// 셋리
public record ConcertSetlistResponse(
        Long sessionId,
        String sessionKey,
        String availability,
        List<SetlistSongResponse> items
) {}