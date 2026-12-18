package com.jpoparchive.back.external.common.http;

import com.jpoparchive.back.admin.entity.ApiCallLog;
import com.jpoparchive.back.admin.repository.ApiCallLogRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class ApiCallLogRecorder {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final ApiCallLogRepository repository;
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(
            1, 1, 0, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(256),
            task -> new Thread(task, "api-call-log"),
            new ThreadPoolExecutor.AbortPolicy()
    );

    public void record(String apiName, Instant calledAt, boolean success) {
        try {
            writer.execute(() -> save(apiName, calledAt, success));
        } catch (RejectedExecutionException e) {
            log.debug("외부 API 이력 대기열 초과 또는 종료: {}", apiName);
        }
    }

    private void save(String apiName, Instant calledAt, boolean success) {
        try {
            repository.save(new ApiCallLog(
                    apiName, LocalDateTime.ofInstant(calledAt, KST), success
            ));
        } catch (RuntimeException e) {
            log.warn("외부 API 이력 저장 실패: {}, 오류={}", apiName, e.getClass().getSimpleName());
        }
    }

    @PreDestroy
    public void shutdown() {
        writer.shutdown();
        try {
            if (!writer.awaitTermination(2, TimeUnit.SECONDS)) {
                writer.shutdownNow();
            }
        } catch (InterruptedException e) {
            writer.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}