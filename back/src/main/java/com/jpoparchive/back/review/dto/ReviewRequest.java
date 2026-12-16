package com.jpoparchive.back.review.dto;

import com.jpoparchive.back.review.entity.ReviewType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;

import java.util.Map;
import java.util.List;

// 후기 등록·수정 요청
public record ReviewRequest(

        @NotNull
        ReviewType reviewType,

        @Positive
        Integer concertId,

        @Size(max = 36)
        String albumId,

        @Size(max = 36)
        String releaseId,

        @Size(max = 36)
        String songId,

        @NotBlank
        @Size(max = 255)
        String title,

        @NotNull
        Map<String, Object> bodyJson,

        Boolean isPublic,

        List<@NotNull @Positive Integer> sessionIds

) {}