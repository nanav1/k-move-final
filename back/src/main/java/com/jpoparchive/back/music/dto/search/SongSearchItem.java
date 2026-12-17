package com.jpoparchive.back.music.dto.search;

public record SongSearchItem(
        String songId,
        String title,
        String artistId,
        String artistName,
        String imageUrl
) {}