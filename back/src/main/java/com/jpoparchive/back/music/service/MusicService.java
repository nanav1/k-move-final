package com.jpoparchive.back.music.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.dto.search.SearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MusicService {

    private final MusicSearchService musicSearchService;
    private final ArtistService artistService;
    private final AlbumService albumService;
    private final SongService songService;

    public SearchResponse<?> search(SearchRequest request) {
        return musicSearchService.search(request);
    }

    public Object detail(String type, String mbid) {

        if (type == null || mbid == null || mbid.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        return switch (type) {
            case "artist" -> artistService.getDetail(mbid);
            case "release-group" -> albumService.getDetail(mbid);
            case "recording" -> songService.getDetail(mbid);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST);
        };
    }
}