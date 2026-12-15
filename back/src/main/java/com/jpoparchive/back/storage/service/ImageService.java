package com.jpoparchive.back.storage.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.exception.SdkException;
import com.jpoparchive.back.member.security.MemberPrincipal;
import software.amazon.awssdk.services.s3.model.S3Exception;
import java.util.Objects;

import java.io.InputStream;
import java.util.HexFormat;

import com.jpoparchive.back.review.repository.ReviewPhotoRepository;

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
    private final ReviewPhotoRepository photoRepository;

    private static final long MAX_IMAGE_SIZE =
            10 * 1024 * 1024;

    private static final Map<String, String> ALLOWED_TYPES =
            Map.of(
                    "image/jpeg", ".jpg",
                    "image/png", ".png",
                    "image/webp", ".webp"
            );

    public String upload(
            MemberPrincipal principal,
            MultipartFile file
    ) {
        if (principal == null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        validateImage(file);

        String extension =
                ALLOWED_TYPES.get(file.getContentType());

        String objectKey =
                "reviews/" + principal.id() + "/"
                        + UUID.randomUUID() + extension;

        try {

            validateImageContent(file);


            return r2StorageService.upload(objectKey, file);

        } catch (IOException | SdkException e) {
            log.error("이미지 업로드 실패", e);
            throw new BusinessException(
                    ErrorCode.IMAGE_UPLOAD_FAILED
            );
        }
    }

    // 실제 이미지 파일 형식 검사
    private void validateImageContent(MultipartFile file)
            throws IOException {

        byte[] bytes;

        try (InputStream inputStream = file.getInputStream()) {
            bytes = inputStream.readNBytes(12);
        }

        if (bytes.length < 12) {
            throw new BusinessException(
                    ErrorCode.INVALID_IMAGE_TYPE
            );
        }

        String header = HexFormat.of().formatHex(bytes);

        String detectedType;

        if (header.startsWith("ffd8ff")) {
            detectedType = "image/jpeg";

        } else if (header.startsWith("89504e470d0a1a0a")) {
            detectedType = "image/png";

        } else if (header.startsWith("52494646")
                && header.substring(16).equals("57454250")) {
            detectedType = "image/webp";

        } else {
            throw new BusinessException(
                    ErrorCode.INVALID_IMAGE_TYPE
            );
        }

        if (!detectedType.equals(file.getContentType())) {
            throw new BusinessException(
                    ErrorCode.INVALID_IMAGE_TYPE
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

    // 이미지 조회
    public byte[] download(
            MemberPrincipal principal,
            Long memberId,
            String fileName
    ) {

        // 파일 식별자 검증
        if (memberId == null || memberId <= 0
                || !fileName.matches(
                "[0-9a-f]{8}-[0-9a-f]{4}-"
                        + "[0-9a-f]{4}-[0-9a-f]{4}-"
                        + "[0-9a-f]{12}\\.(jpg|png|webp)"
        )) {

            throw new BusinessException(
                    ErrorCode.BAD_REQUEST
            );
        }

        String objectKey =
                "reviews/" + memberId + "/" + fileName;

        // 이미지 접근 권한 검증
        boolean isOwner = principal != null
                && Objects.equals(principal.id(), memberId);

        if (!isOwner &&
                !photoRepository
                        .existsByObjectKeyAndReview_PublicVisibleTrue(
                                objectKey
                        )) {

            throw new BusinessException(
                    ErrorCode.NOT_FOUND
            );
        }

        // R2에서 실제 이미지 조회
        try (var response =
                     r2StorageService.download(objectKey)) {

            byte[] bytes = response.readNBytes(
                    (int) MAX_IMAGE_SIZE + 1
            );

            if (bytes.length > MAX_IMAGE_SIZE) {
                throw new BusinessException(
                        ErrorCode.IMAGE_SIZE_EXCEEDED
                );
            }

            return bytes;

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                throw new BusinessException(
                        ErrorCode.NOT_FOUND
                );
            }

            log.error("이미지 조회 실패", e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );

        } catch (IOException | SdkException e) {

            log.error("이미지 조회 실패", e);

            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE
            );
        }
    }
}