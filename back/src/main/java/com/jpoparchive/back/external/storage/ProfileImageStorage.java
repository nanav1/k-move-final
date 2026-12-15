package com.jpoparchive.back.external.storage;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PreDestroy;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 프로필 이미지 저장소
@Service
public class ProfileImageStorage {

    private final Map<String, byte[]> memory =
            new ConcurrentHashMap<>();

    private final S3Client s3;
    private final String bucket;

    public ProfileImageStorage(
            Environment environment,
            @Value("${app.profile.storage:memory}") String mode,
            @Value("${R2_ACCOUNT_ID:}") String accountId,
            @Value("${R2_ACCESS_KEY_ID:}") String accessKey,
            @Value("${R2_SECRET_ACCESS_KEY:}") String secretKey,
            @Value("${R2_BUCKET:}") String bucket
    ) {
        this.bucket = bucket;

        // 개발 환경에서는 메모리 저장 허용
        if ("memory".equals(mode)
                && environment.acceptsProfiles(
                Profiles.of("(dev | test) & !prod"))) {
            this.s3 = null;
            return;
        }

        // 실제 R2 연결
        if (!"r2".equals(mode)
                || accountId.isBlank()
                || accessKey.isBlank()
                || secretKey.isBlank()
                || bucket.isBlank()) {
            throw new IllegalStateException(
                    "R2 저장소 설정을 확인해주세요."
            );
        }

        this.s3 = S3Client.builder()
                .endpointOverride(URI.create(
                        "https://" + accountId
                                + ".r2.cloudflarestorage.com"))
                .region(Region.of("auto"))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(
                                        accessKey, secretKey)))
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .chunkedEncodingEnabled(false)
                                .build())
                .overrideConfiguration(c ->
                        c.apiCallTimeout(Duration.ofSeconds(15)))
                .build();
    }

    // 사진 저장
    public void put(
            String key,
            byte[] bytes,
            String contentType
    ) {
        if (s3 == null) {
            memory.put(key, bytes);
            return;
        }

        try {
            s3.putObject(
                    r -> r.bucket(bucket)
                            .key("profiles/" + key)
                            .contentType(contentType),
                    RequestBody.fromBytes(bytes)
            );
        } catch (SdkException e) {
            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    // 사진 조회
    public byte[] get(String key) {

        if (s3 == null) {
            byte[] bytes = memory.get(key);

            if (bytes == null) {
                throw new BusinessException(
                        ErrorCode.NOT_FOUND);
            }

            return bytes;
        }

        try {
            return s3.getObjectAsBytes(
                    r -> r.bucket(bucket)
                            .key("profiles/" + key)
            ).asByteArray();

        } catch (NoSuchKeyException e) {
            throw new BusinessException(
                    ErrorCode.NOT_FOUND);

        } catch (SdkException e) {
            throw new BusinessException(
                    ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    // 사진 삭제
    public void delete(String key) {

        if (s3 == null) {
            memory.remove(key);
            return;
        }

        s3.deleteObject(
                r -> r.bucket(bucket)
                        .key("profiles/" + key));
    }

    @PreDestroy
    public void close() {
        if (s3 != null) {
            s3.close();
        }
    }
}