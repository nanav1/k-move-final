package com.jpoparchive.back.storage.service;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.S3Object;
import software.amazon.awssdk.services.s3.paginators.ListObjectsV2Iterable;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class R2StorageQuotaTest {

    private final AtomicLong storedBytes = new AtomicLong();
    private JdbcTemplate jdbc;
    private R2StorageQuota quota;

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa", ""
        );
        new ResourceDatabasePopulator(new ClassPathResource(
                "db/migration/V11__add_r2_upload_reservations.sql")).execute(dataSource);
        jdbc = new JdbcTemplate(dataSource);

        S3Client s3 = mock(S3Client.class);
        when(s3.listObjectsV2Paginator(any(ListObjectsV2Request.class)))
                .thenAnswer(call -> new ListObjectsV2Iterable(s3, call.getArgument(0)));
        when(s3.listObjectsV2(any(ListObjectsV2Request.class)))
                .thenAnswer(call -> {
                    ListObjectsV2Request request = call.getArgument(0);
                    if (request.continuationToken() == null) {
                        return ListObjectsV2Response.builder()
                                .isTruncated(true)
                                .nextContinuationToken("reviews")
                                .contents(object("profiles/existing.png", 100))
                                .build();
                    }
                    return ListObjectsV2Response.builder()
                            .isTruncated(false)
                            .contents(object("reviews/new.png", storedBytes.get()))
                            .build();
                });
        quota = new R2StorageQuota(jdbc, s3, new DataSourceTransactionManager(dataSource), 1000);
    }

    @Test
    void countsExistingObjectsAcrossPrefixesAndPages() {
        storedBytes.set(500);

        assertThatThrownBy(() -> quota.upload("bucket", 401, this::unexpectedUpload))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.STORAGE_QUOTA_EXCEEDED));

        quota.upload("bucket", 400, () -> storedBytes.addAndGet(400));
        assertThat(storedBytes.get()).isEqualTo(900);
        assertThat(activeReservations()).isZero();
    }

    @Test
    void accountsForAnAmbiguousFailureUntilItsReservationExpires() {
        RuntimeException timeout = new RuntimeException("R2 response timed out");
        assertThatThrownBy(() -> quota.upload("bucket", 600, () -> { throw timeout; }))
                .isSameAs(timeout);
        assertThat(activeReservations()).isEqualTo(1);

        assertThatThrownBy(() -> quota.upload("bucket", 400, this::unexpectedUpload))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.STORAGE_QUOTA_EXCEEDED));

        jdbc.update("""
                UPDATE r2_upload_reservations
                SET expires_at = TIMESTAMPADD(MINUTE, -1, CURRENT_TIMESTAMP(6))
                WHERE expires_at IS NOT NULL
                """);
        quota.upload("bucket", 400, () -> storedBytes.addAndGet(400));
        assertThat(activeReservations()).isZero();
    }

    @Test
    void concurrentUploadsCannotBothUseTheSameSpace() throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            var first = executor.submit(() -> uploadTogether(ready, start));
            var second = executor.submit(() -> uploadTogether(ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(first.get(10, TimeUnit.SECONDS) + second.get(10, TimeUnit.SECONDS)).isEqualTo(1);
            assertThat(storedBytes.get()).isEqualTo(600);
        } finally {
            executor.shutdownNow();
        }
    }

    private int uploadTogether(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent upload did not start");
        }
        try {
            quota.upload("bucket", 600, () -> storedBytes.addAndGet(600));
            return 1;
        } catch (BusinessException error) {
            assertThat(error.getErrorCode()).isEqualTo(ErrorCode.STORAGE_QUOTA_EXCEEDED);
            return 0;
        }
    }

    private int activeReservations() {
        return jdbc.queryForObject("""
                SELECT COUNT(*) FROM r2_upload_reservations WHERE expires_at IS NOT NULL
                """, Integer.class);
    }

    private static S3Object object(String key, long size) {
        return S3Object.builder().key(key).size(size).build();
    }

    private void unexpectedUpload() {
        throw new AssertionError("Quota check should reject before calling R2");
    }
}
