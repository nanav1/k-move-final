package com.jpoparchive.back.storage.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.storage.dto.ImageUploadResponse;
import com.jpoparchive.back.storage.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;


import com.jpoparchive.back.member.security.MemberPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;


@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.r2.enabled",
        havingValue = "true"
)
public class ImageController {

    private final ImageService imageService;

    // 이미지 업로드
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ImageUploadResponse> upload(
            @AuthenticationPrincipal MemberPrincipal principal,
            @RequestParam("file") MultipartFile file
    ) {
        String objectKey = imageService.upload(principal, file);

        return ApiResponse.success(
                new ImageUploadResponse(objectKey)
        );
    }

    // 이미지 조회
    @GetMapping("/reviews/{memberId}/{fileName}")
    public ResponseEntity<byte[]> download(
            @AuthenticationPrincipal MemberPrincipal principal,
            @PathVariable Long memberId,
            @PathVariable String fileName
    ) {

        byte[] image = imageService.download(
                principal,
                memberId,
                fileName
        );

        String contentType;

        if (fileName.endsWith(".jpg")) {
            contentType = "image/jpeg";
        } else if (fileName.endsWith(".png")) {
            contentType = "image/png";
        } else {
            contentType = "image/webp";
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(image);
    }
}