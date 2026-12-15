package com.jpoparchive.back.music.controller;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.music.dto.album.AlbumSummary;
import com.jpoparchive.back.music.dto.artist.ArtistResponse;
import com.jpoparchive.back.music.service.ArtistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/artists")
public class ArtistController {

    private final ArtistService artistService;

    // 아티스트 기본 정보 조회
    @GetMapping("/{mbid}")
    public ApiResponse<ArtistResponse> getArtist(
            @PathVariable String mbid) {

        return ApiResponse.success(
                artistService.getArtistInfo(mbid)
        );
    }

    // 최근 음반 조회
    @GetMapping("/{mbid}/albums/recent")
    public ApiResponse<List<AlbumSummary>> getRecentAlbums(
            @PathVariable String mbid) {

        return ApiResponse.success(
                artistService.getRecentAlbums(mbid)
        );
    }

    // 음반 목록 조회
    @GetMapping("/{mbid}/albums")
    public ApiResponse<List<AlbumSummary>> getAlbums(
            @PathVariable String mbid,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {

        if (limit < 1 || limit > 100 || offset < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }

        return ApiResponse.success(
                artistService.getAlbums(mbid, limit, offset)
        );
    }
}