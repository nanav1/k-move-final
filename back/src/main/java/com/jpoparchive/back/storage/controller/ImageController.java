package com.jpoparchive.back.storage.controller;

import com.jpoparchive.back.common.response.ApiResponse;
import com.jpoparchive.back.storage.dto.ImageUploadResponse;
import com.jpoparchive.back.storage.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
            @RequestParam("file") MultipartFile file
    ) {
        String objectKey = imageService.upload(file);

        return ApiResponse.success(
                new ImageUploadResponse(objectKey)
        );
    }
}