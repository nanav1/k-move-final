package com.jpoparchive.back.member.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 즐겨찾기 등록 요청
public record AddFavoriteRequest(

        @NotBlank
        @Size(max = 36)
        String artistId

) {}