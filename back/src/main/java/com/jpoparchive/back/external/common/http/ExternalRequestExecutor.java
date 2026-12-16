package com.jpoparchive.back.external.common.http;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
public class ExternalRequestExecutor {

    private static final int CONNECT_TIMEOUT_SECONDS = 2;
    private static final int READ_TIMEOUT_SECONDS = 3;
    private static final int REQUEST_TIMEOUT_SECONDS = 8;
    private static final int WORKER_COUNT = 8;
    private static final int QUEUE_CAPACITY = 32;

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

    // 재시도 없이 요청
    public <T> T get(RestClient client, Class<T> responseType, String uri, Object... variables) {
        return execute(client, responseType, null, 1, uri, variables);
    }

    // 호출 간격 제어 및 재시도를 포함한 요청
    public <T> T getWithRetry(RestClient client, Class<T> responseType,
                              RateLimiter rateLimiter, String uri, Object... variables) {
        return execute(client, responseType, rateLimiter, RetryPolicy.MAX_ATTEMPTS, uri, variables);
    }

    private <T> T execute(RestClient client, Class<T> responseType, RateLimiter rateLimiter,
                          int maxAttempts, String uri, Object... variables) {

        // 작업 대기열에서 기다리는 시간도 전체 제한 시간에 포함
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(REQUEST_TIMEOUT_SECONDS);
        Future<T> future;

        try {
            future = workers.submit(() ->
                    runAttempts(client, responseType, rateLimiter, maxAttempts, deadlineNanos, uri, variables)
            );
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
            // 완료되지 않은 작업은 취소하고 대기열에서도 제거
            if (!future.isDone()) {
                future.cancel(true);
            }

            if (future instanceof Runnable task) {
                workers.remove(task);
            }
        }
    }

    private <T> T runAttempts(RestClient client, Class<T> responseType, RateLimiter rateLimiter,
                              int maxAttempts, long deadlineNanos, String uri, Object... variables)
            throws InterruptedException {

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {

            checkDeadline(deadlineNanos);

            if (rateLimiter != null) {
                rateLimiter.acquire(deadlineNanos);
            }

            checkDeadline(deadlineNanos);

            try {
                log.info("외부 API 요청: 시도={}/{}, URI={}, 시작 시각(ms)={}",
                        attempt, maxAttempts, uri, System.currentTimeMillis());

                T result = client.get()
                        .uri(uri, variables)
                        .retrieve()
                        .body(responseType);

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

                // 남은 제한 시간 내에 재시도할 수 없다면 요청 종료
                if (delayNanos >= deadlineNanos - System.nanoTime()) {
                    throw convertException(e);
                }

                log.info("외부 API 재시도 대기: URI={}, 대기 시간(ms)={}", uri, delayMillis);

                TimeUnit.NANOSECONDS.sleep(delayNanos);
            }
        }

        throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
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

    // 외부 API 오류를 공통 비즈니스 예외로 변환
    private BusinessException convertException(
            RuntimeException error
    ) {
        if (error instanceof RestClientResponseException response) {

            return switch (response.getStatusCode().value()) {
                case 404 ->
                        new BusinessException(ErrorCode.NOT_FOUND);

                case 429 ->
                        new BusinessException(ErrorCode.TOO_MANY_REQUESTS);

                default ->
                        new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
            };
        }

        return new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
    }
}