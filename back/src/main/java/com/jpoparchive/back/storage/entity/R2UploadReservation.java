package com.jpoparchive.back.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "r2_upload_reservations", indexes = {
        @Index(name = "idx_r2_reservations_bucket_expiry", columnList = "bucket, expires_at")
})
public class R2UploadReservation {

    @Id
    @Column(length = 80)
    private String id;

    @Column(nullable = false, length = 63)
    private String bucket;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    protected R2UploadReservation() {
    }
}
