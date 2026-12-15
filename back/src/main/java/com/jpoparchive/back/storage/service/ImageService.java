package com.jpoparchive.back.storage.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.r2.enabled",
        havingValue = "true"
)
public class ImageService {

    private final R2StorageService r2StorageService;

    private static final long MAX_IMAGE_SIZE =
            10 * 1024 * 1024;

    private static final Map<String, String> ALLOWED_TYPES =
            Map.of(
                    "image/jpeg", ".jpg",
                    "image/png", ".png",
                    "image/webp", ".webp"
            );

    public String upload(MultipartFile file) {

        validateImage(file);

        String extension =
                ALLOWED_TYPES.get(file.getContentType());

        String objectKey =
                "reviews/" + UUID.randomUUID() + extension;

        try {
            return r2StorageService.upload(objectKey, file);

        } catch (IOException | SdkException e) {
            log.error("이미지 업로드 실패", e);
            throw new BusinessException(
                    ErrorCode.IMAGE_UPLOAD_FAILED
            );
        }
    }

    private void validateImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.EMPTY_IMAGE
            );
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException(
                    ErrorCode.IMAGE_SIZE_EXCEEDED
            );
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !ALLOWED_TYPES.containsKey(contentType)) {
            throw new BusinessException(
                    ErrorCode.INVALID_IMAGE_TYPE
            );
        }
    }
}