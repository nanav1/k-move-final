package com.jpoparchive.back.storage.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.IOException;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.r2.enabled",
        havingValue = "true"
)
public class R2StorageService {

    private final S3Client s3Client;
    private final R2StorageQuota quota;

    @Value("${app.r2.bucket}")
    private String bucket;

    // MultipartFile 업로드
    public String upload(
            String objectKey,
            MultipartFile file
    ) throws IOException {

        return upload(
                objectKey,
                file.getBytes(),
                file.getContentType()
        );
    }


    // 이미지 바이너리 데이터 업로드
    public String upload(
            String objectKey,
            byte[] bytes,
            String contentType
    ) {

        PutObjectRequest request =
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .contentType(contentType)
                        .build();

        quota.upload(bucket, bytes.length,
                () -> s3Client.putObject(request, RequestBody.fromBytes(bytes)));

        return objectKey;
    }

    public ResponseInputStream<GetObjectResponse> download(
            String objectKey
    ) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        return s3Client.getObject(request);
    }

    // 삭제
    public void delete(String objectKey) {

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        s3Client.deleteObject(request);
    }

    // 실제 파일 존재 여부 확인
    public boolean exists(String objectKey) {

        try {
            s3Client.headObject(
                    HeadObjectRequest.builder()
                            .bucket(bucket)
                            .key(objectKey)
                            .build()
            );

            return true;

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                return false;
            }

            throw e;
        }
    }

    // 후기 이미지 목록 조회
    public Iterable<S3Object> listReviewImages() {

        ListObjectsV2Request request =
                ListObjectsV2Request.builder()
                        .bucket(bucket)
                        .prefix("reviews/")
                        .build();

        return s3Client
                .listObjectsV2Paginator(request)
                .contents();
    }
}
