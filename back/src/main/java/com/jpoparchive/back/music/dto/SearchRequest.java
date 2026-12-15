package com.jpoparchive.back.music.dto;

public record SearchRequest(
        String query,
        String type
) {
}
