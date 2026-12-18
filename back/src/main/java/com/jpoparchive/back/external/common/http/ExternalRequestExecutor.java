package com.jpoparchive.back.external.common.http;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalRequestExecutor {

    private static final int CONNECT_TIMEOUT_SECONDS = 2;
    private static final int READ_TIMEOUT_SECONDS = 3;
    private static final int REQUEST_TIMEOUT_SECONDS = 8;
    private static final int WORKER_COUNT = 8;
    private static final int QUEUE_CAPACITY = 32;

    private final ApiCallLogRecorder callLogRecorder;

    private final ThreadPoolExecutor workers = new ThreadPoolExecutor(
            WORKER_COUNT, WORKER_COUNT,
            0, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(QUEUE_CAPACITY),
            new ThreadPoolExecutor.AbortPolicy()
    );

    public static JdkClientHttpRequestFactory requestFactory() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(READ_TIMEOUT_SECONDS));

        return factory;
    }

    public <T> T get(
            String apiName, RestClient client, Class<T> responseType,
            String uri, Object... variables
    ) {
        return execute(apiName, client, responseType, null, 1, uri, variables);
    }

    public <T> T getWithRetry(
            String apiName, RestClient client, Class<T> responseType,
            RateLimiter rateLimiter, String uri, Object... variables
    ) {
        return execute(apiName, client, responseType, rateLimiter,
                RetryPolicy.MAX_ATTEMPTS, uri, variables);
    }

    private <T> T execute(
            String apiName, RestClient client, Class<T> responseType,
            RateLimiter rateLimiter, int maxAttempts, String uri, Object... variables
    ) {
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(REQUEST_TIMEOUT_SECONDS);
        Future<T> future;

        try {
            future = workers.submit(() -> runAttempts(
                    apiName, client, responseType, rateLimiter, maxAttempts,
                    deadlineNanos, uri, variables
            ));
        } catch (RejectedExecutionException e) {
            log.warn("외부 API 요청 대기열 초과: {}", uri);
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }

        try {
            long remainingNanos = Math.max(0, deadlineNanos - System.nanoTime());
            return future.get(remainingNanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException e) {
            log.warn("외부 API 요청 시간 초과: {}", uri);
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof BusinessException businessException) {
                throw businessException;
            }

            log.warn("외부 API 요청 처리 실패: {}", uri, e.getCause());
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        } finally {
            if (!future.isDone()) {
                future.cancel(true);
            }
            if (future instanceof Runnable task) {
                workers.remove(task);
            }
        }
    }

    private <T> T runAttempts(
            String apiName, RestClient client, Class<T> responseType, RateLimiter rateLimiter,
            int maxAttempts, long deadlineNanos, String uri, Object... variables
    ) throws InterruptedException {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            checkDeadline(deadlineNanos);

            if (rateLimiter != null) {
                rateLimiter.acquire(deadlineNanos);
            }

            checkDeadline(deadlineNanos);

            try {
                log.info("외부 API 요청: 시도={}/{}, URI={}, 시작 시각(ms)={}",
                        attempt, maxAttempts, uri, System.currentTimeMillis());

                T result = requestOnce(apiName, client, responseType, uri, variables);
                checkDeadline(deadlineNanos);

                log.info("외부 API 요청 성공: 시도={}/{}, URI={}", attempt, maxAttempts, uri);
                return result;
            } catch (RuntimeException e) {
                log.warn("외부 API 요청 실패: 시도={}/{}, URI={}, 오류={}",
                        attempt, maxAttempts, uri, e.toString());

                if (attempt == maxAttempts || !RetryPolicy.isRetryable(e)) {
                    throw convertException(e);
                }

                long delayMillis = RetryPolicy.delayMillis(e);
                long delayNanos = TimeUnit.MILLISECONDS.toNanos(delayMillis);

                if (delayNanos >= deadlineNanos - System.nanoTime()) {
                    throw convertException(e);
                }

                log.info("외부 API 재시도 대기: URI={}, 대기 시간(ms)={}", uri, delayMillis);
                TimeUnit.NANOSECONDS.sleep(delayNanos);
            }
        }

        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }

    private <T> T requestOnce(
            String apiName, RestClient client, Class<T> responseType, String uri, Object... variables
    ) {
        Instant calledAt = Instant.now();
        boolean success = false;

        try {
            T result = client.get().uri(uri, variables).retrieve().body(responseType);
            success = true;
            return result;
        } finally {
            callLogRecorder.record(apiName, calledAt, success);
        }
    }

    private void checkDeadline(long deadlineNanos) throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }

        if (deadlineNanos - System.nanoTime() <= 0) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    @PreDestroy
    public void shutdown() {
        workers.shutdownNow();
    }

    private BusinessException convertException(RuntimeException error) {
        if (error instanceof RestClientResponseException response) {
            return switch (response.getStatusCode().value()) {
                case 404 -> new BusinessException(ErrorCode.NOT_FOUND);
                case 429 -> new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
                default -> new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            };
        }

        return new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }
}