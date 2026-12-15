package com.jpoparchive.back.music.dto.album;

import java.util.List;

public record AlbumDetailResponse(
        AlbumResponse album,
        List<TrackResponse> tracks
) {}