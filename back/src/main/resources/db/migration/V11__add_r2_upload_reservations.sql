CREATE TABLE r2_upload_reservations (
    id VARCHAR(80) NOT NULL,
    bucket VARCHAR(63) NOT NULL,
    size_bytes BIGINT NOT NULL,
    expires_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    INDEX idx_r2_reservations_bucket_expiry (bucket, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
