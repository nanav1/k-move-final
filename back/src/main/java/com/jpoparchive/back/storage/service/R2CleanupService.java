package com.jpoparchive.back.storage.service;

import com.jpoparchive.back.review.service.ReviewPhotoService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.services.s3.model.S3Object;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import jakarta.annotation.PostConstruct;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = {
                "app.r2.enabled",
                "app.r2.cleanup.enabled"
        },
        havingValue = "true"
)
public class R2CleanupService {

    private final R2StorageService storage;
    private final ReviewPhotoService reviewPhotoService;

    @Value("${app.r2.cleanup.grace-hours:24}")
    private long graceHours;

    @Value("${app.r2.bucket}")
    private String bucket;

    @Value("${app.r2.cleanup.bucket:}")
    private String cleanupBucket;

    // 후기 이미지 객체 키 형식
    private static final Pattern IMAGE_KEY_PATTERN =
            Pattern.compile(
                    "^reviews/([1-9][0-9]*)/"
                            + "[0-9a-f]{8}-[0-9a-f]{4}-"
                            + "[0-9a-f]{4}-[0-9a-f]{4}-"
                            + "[0-9a-f]{12}\\.(jpg|png|webp)$"
            );


    // 미사용 후기 이미지 자동 정리
    @Scheduled(
            fixedDelayString =
                    "${app.r2.cleanup.interval-ms:3600000}",
            initialDelay = 60000
    )
    public void cleanup() {

        log.info("미사용 후기 이미지 정리 시작");

        Instant cutoff = Instant.now()
                .minus(
                        Math.max(24L, graceHours),
                        ChronoUnit.HOURS
                );

        try {

            for (S3Object object : storage.listReviewImages()) {

                // 유예 시간이 지나지 않은 이미지 제외
                if (object.lastModified() == null
                        || object.lastModified().isAfter(cutoff)) {
                    continue;
                }

                String objectKey = object.key();

                Matcher matcher =
                        IMAGE_KEY_PATTERN.matcher(objectKey);

                // 후기 이미지 형식이 아닌 객체 제외
                if (!matcher.matches()) {
                    continue;
                }

                Long memberId;

                try {
                    memberId = Long.valueOf(matcher.group(1));

                } catch (NumberFormatException e) {
                    continue;
                }

                // 참조되지 않는 이미지만 삭제
                reviewPhotoService.deleteIfUnused(
                        memberId,
                        objectKey
                );
            }

        } catch (RuntimeException e) {

            log.error("미사용 이미지 정리 실패", e);
        }

        log.info("미사용 후기 이미지 정리 종료");
    }

    // 자동 정리 대상 버킷 검증
    @PostConstruct
    public void validateCleanupConfig() {

        if (cleanupBucket.isBlank()
                || !bucket.equals(cleanupBucket)
                || "jpop-archive-dev".equals(bucket)) {

            throw new IllegalStateException(
                    "R2 자동 정리 대상 버킷 설정을 확인해주세요."
            );
        }
    }
}