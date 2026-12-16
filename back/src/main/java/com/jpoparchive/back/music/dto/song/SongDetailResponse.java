package com.jpoparchive.back.music.dto.song;

import com.jpoparchive.back.music.dto.album.AlbumSummary;

import java.util.List;

public record SongDetailResponse(
        SongResponse song,
        List<AlbumSummary> albums
) {}