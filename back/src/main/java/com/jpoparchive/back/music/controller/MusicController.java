package com.jpoparchive.back.music.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.music.dto.SearchRequest;
import com.jpoparchive.back.music.service.MusicService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MusicController {

    private final MusicService musicService;

    public MusicController(MusicService musicService){
        this.musicService = musicService;
    }

    @GetMapping("/api/search")
    public ApiResponse<Map<?,?>> search(@ModelAttribute SearchRequest request) {
        System.out.println(request);
        return  ApiResponse.success(musicService.search(request));
    }

    @GetMapping("/api/detail")
    public ApiResponse<Map<?,?>> detail (
            @RequestParam String type,
            @RequestParam String mbid){

        return ApiResponse.success(musicService.detail(type, mbid));
    }

}
