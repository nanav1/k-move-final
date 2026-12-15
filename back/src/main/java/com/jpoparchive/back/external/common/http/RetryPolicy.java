package com.jpoparchive.back.external.common.http;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class RetryPolicy {

    public static final int MAX_ATTEMPTS = 3;
    private static final long DEFAULT_DELAY_MS = 1100;

    private RetryPolicy() {
    }

    public static boolean isRetryable(RuntimeException error) {

        // 재시도 대상 HTTP 상태 코드
        if (error instanceof RestClientResponseException response) {
            return switch (response.getStatusCode().value()) {
                case 429, 500, 502, 503, 504 -> true;
                default -> false;
            };
        }

        // 연결 및 읽기 타임아웃 확인
        if (error instanceof ResourceAccessException) {
            for (Throwable cause = error; cause != null; cause = cause.getCause()) {
                if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                    return true;
                }
            }
        }

        return false;
    }

    public static long delayMillis(RuntimeException error) {

        if (!(error instanceof RestClientResponseException response)) {
            return DEFAULT_DELAY_MS;
        }

        if (response.getResponseHeaders() == null) {
            return DEFAULT_DELAY_MS;
        }

        String retryAfter = response.getResponseHeaders().getFirst("Retry-After");

        if (retryAfter == null) {
            return DEFAULT_DELAY_MS;
        }

        retryAfter = retryAfter.trim();

        // 초 단위로 전달된 대기 시간
        try {
            long seconds = Long.parseLong(retryAfter);
            return seconds >= 0 ? Math.multiplyExact(seconds, 1000) : DEFAULT_DELAY_MS;
        } catch (ArithmeticException e) {
            return Long.MAX_VALUE;
        } catch (NumberFormatException e) {
            // 숫자가 아니면 HTTP 날짜 형식으로 확인
        }

        try {
            ZonedDateTime retryTime = ZonedDateTime.parse(retryAfter, DateTimeFormatter.RFC_1123_DATE_TIME);
            return Math.max(0, Duration.between(ZonedDateTime.now(), retryTime).toMillis());
        } catch (DateTimeParseException e) {
            return DEFAULT_DELAY_MS;
        } catch (ArithmeticException e) {
            return Long.MAX_VALUE;
        }
    }
}