package com.jpoparchive.back.music.dto.album;

public record TrackResponse(
        String trackId,
        String songId,
        Integer discNo,
        String trackNumber,
        Integer trackPosition,
        String title,
        Long durationMs
) {}
