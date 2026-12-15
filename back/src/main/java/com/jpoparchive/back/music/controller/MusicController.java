package com.jpoparchive.back.music.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.dto.search.SearchResponse;
import com.jpoparchive.back.music.service.MusicService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MusicController {

    private final MusicService musicService;

    @GetMapping("/api/search")
    public ApiResponse<SearchResponse<?>> search(@ModelAttribute SearchRequest request) {
        return ApiResponse.success(musicService.search(request));
    }

    @GetMapping("/api/detail")
    public ApiResponse<Object> detail(
            @RequestParam String type,
            @RequestParam String mbid) {

        return ApiResponse.success(musicService.detail(type, mbid));
    }
}