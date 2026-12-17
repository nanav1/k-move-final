package com.jpoparchive.back.music.controller;

import com.jpoparchive.back.common.response.ApiResponse;

import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.dto.search.SearchResponse;

import com.jpoparchive.back.music.service.MusicService;
import com.jpoparchive.back.music.service.MusicImageService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;
    private final MusicImageService musicImageService;


    // 음악 검색
    @GetMapping("/api/search")
    public ApiResponse<SearchResponse<?>> search(
            @ModelAttribute SearchRequest request
    ) {

        return ApiResponse.success(
                musicService.search(request)
        );
    }


    // 음악 상세 조회
    @GetMapping("/api/detail")
    public ApiResponse<Object> detail(
            @RequestParam String type,
            @RequestParam String mbid
    ) {

        return ApiResponse.success(
                musicService.detail(type, mbid)
        );
    }


    // 음악 이미지 조회
    @GetMapping("/api/music/image")
    public ApiResponse<MusicImageResponse> getImage(
            @RequestParam String type,
            @RequestParam String mbid
    ) {

        String imageUrl =
                musicImageService.getImage(type, mbid);

        return ApiResponse.success(
                new MusicImageResponse(imageUrl)
        );
    }


    // 이미지 조회 응답
    public record MusicImageResponse(
            String imageUrl
    ) {}
}