package com.jpoparchive.back.music.search;

public record SearchAssistName(
        String targetType,
        String originalName,
        String koreanName,
        String searchName,
        String aliasName,
        String relatedArtistName
) {
}