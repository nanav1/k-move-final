package com.jpoparchive.back.storage.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.r2.enabled", havingValue = "true")
public class R2StorageQuota {

    private final JdbcTemplate jdbc;
    private final S3Client s3Client;
    private final long maxBytes;
    private final TransactionTemplate transactions;

    public R2StorageQuota(
            JdbcTemplate jdbc,
            S3Client s3Client,
            PlatformTransactionManager transactionManager,
            @Value("${app.r2.quota.max-bytes:5000000000}") long maxBytes
    ) {
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("R2 저장량 상한은 0바이트보다 커야 합니다.");
        }
        this.jdbc = jdbc;
        this.s3Client = s3Client;
        this.maxBytes = maxBytes;
        this.transactions = new TransactionTemplate(transactionManager);
        this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    void upload(String bucket, long sizeBytes, Runnable putObject) {
        if (sizeBytes > maxBytes) {
            throw new BusinessException(ErrorCode.STORAGE_QUOTA_EXCEEDED);
        }

        String reservationId = "upload:" + UUID.randomUUID();
        reserve(bucket, sizeBytes, reservationId);

        RuntimeException failure = transactions.execute(status -> {
            lockBucket(bucket);

            // R2 호출 제한 시간(30초)이 지난 뒤에도 예약이 남도록 확인한다.
            int available = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM r2_upload_reservations
                    WHERE id = ? AND expires_at > TIMESTAMPADD(MINUTE, 1, CURRENT_TIMESTAMP(6))
                    """, Integer.class, reservationId);
            if (available == 0) {
                throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            }

            try {
                putObject.run();
            } catch (RuntimeException e) {
                // 응답 타임아웃 시에도 R2에 저장됐을 수 있어 잠시 예약을 유지한다.
                jdbc.update("""
                        UPDATE r2_upload_reservations
                        SET expires_at = TIMESTAMPADD(MINUTE, 5, CURRENT_TIMESTAMP(6))
                        WHERE id = ?
                        """, reservationId);
                return e;
            }

            jdbc.update("DELETE FROM r2_upload_reservations WHERE id = ?", reservationId);
            return null;
        });

        if (failure != null) {
            throw failure;
        }
    }

    private void reserve(String bucket, long sizeBytes, String reservationId) {
        transactions.executeWithoutResult(status -> {
            lockBucket(bucket);
            jdbc.update("""
                    DELETE FROM r2_upload_reservations
                    WHERE bucket = ? AND expires_at <= CURRENT_TIMESTAMP(6)
                    """, bucket);

            long reservedBytes = jdbc.queryForObject("""
                    SELECT COALESCE(SUM(size_bytes), 0) FROM r2_upload_reservations
                    WHERE bucket = ? AND expires_at IS NOT NULL
                    """, Long.class, bucket);
            long storedBytes = s3Client.listObjectsV2Paginator(
                            ListObjectsV2Request.builder().bucket(bucket).build())
                    .contents().stream()
                    .mapToLong(S3Object::size)
                    .sum();

            if (storedBytes > maxBytes - sizeBytes
                    || reservedBytes > maxBytes - sizeBytes - storedBytes) {
                throw new BusinessException(ErrorCode.STORAGE_QUOTA_EXCEEDED);
            }

            jdbc.update("""
                    INSERT INTO r2_upload_reservations (id, bucket, size_bytes, expires_at)
                    VALUES (?, ?, ?, TIMESTAMPADD(MINUTE, 5, CURRENT_TIMESTAMP(6)))
                    """, reservationId, bucket, sizeBytes);
        });
    }

    private void lockBucket(String bucket) {
        // 만료 시간이 없는 버킷 행을 갱신해 현재 트랜잭션 동안 쓰기 잠금을 획득한다.
        jdbc.update("""
                INSERT INTO r2_upload_reservations (id, bucket, size_bytes, expires_at)
                VALUES (?, ?, 0, NULL)
                ON DUPLICATE KEY UPDATE id = id
                """, "bucket:" + bucket, bucket);
    }
}
