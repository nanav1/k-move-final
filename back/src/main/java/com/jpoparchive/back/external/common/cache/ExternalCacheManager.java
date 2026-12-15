package com.jpoparchive.back.external.common.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;
import java.util.function.Supplier;

// 캐시 관리
@Slf4j
@Component
public class ExternalCacheManager {

    private static final int WAIT_TIMEOUT_SECONDS = 8;

    private final Cache<ExternalCacheKey, Object> shortTermCache;
    private final Cache<ExternalCacheKey, Object> longTermCache;

    // 처리 중인 외부 API 요청 관리
    private final ConcurrentHashMap<FlightKey, CompletableFuture<Object>> inFlight =
            new ConcurrentHashMap<>();

    public ExternalCacheManager(
            @Qualifier("shortTermCache")
            Cache<ExternalCacheKey, Object> shortTermCache,

            @Qualifier("longTermCache")
            Cache<ExternalCacheKey, Object> longTermCache) {

        this.shortTermCache = shortTermCache;
        this.longTermCache = longTermCache;
    }

    // 캐시 조회 및 외부 API 요청
    public <T> T get(
            CacheType cacheType,
            ExternalCacheKey key,
            Class<T> responseType,
            Supplier<T> loader,
            Predicate<T> cacheCondition) {

        Cache<ExternalCacheKey, Object> cache = selectCache(cacheType);

        // 캐시 적중 시 즉시 반환
        Object cached = cache.getIfPresent(key);

        if (cached != null) {
            log.debug("캐시 적중: {}", key);
            return responseType.cast(cached);
        }

        FlightKey flightKey = new FlightKey(cacheType, key);

        CompletableFuture<Object> future = new CompletableFuture<>();

        CompletableFuture<Object> existing =
                inFlight.putIfAbsent(flightKey, future);

        // 동일한 요청이 진행 중이면 결과 공유
        if (existing != null) {
            log.debug("진행 중인 요청 공유: {}", key);
            return await(existing, responseType);
        }

        try {
            // 중복 API 호출 방지를 위한 이중 확인
            cached = cache.asMap().get(key);

            if (cached != null) {
                future.complete(cached);
                return responseType.cast(cached);
            }

            log.debug("외부 API 호출: {}", key);

            T result = loader.get();

            // 저장 조건을 충족하는 응답만 캐시에 저장
            if (result != null && cacheCondition.test(result)) {
                cache.put(key, result);
            }

            future.complete(result);

            return result;

        } catch (RuntimeException | Error e) {
            // 대기 중인 요청에도 동일한 예외 전달
            future.completeExceptionally(e);
            throw e;

        } finally {
            inFlight.remove(flightKey, future);
        }
    }

    // 별도 저장 조건이 없는 캐시 조회
    public <T> T get(
            CacheType cacheType,
            ExternalCacheKey key,
            Class<T> responseType,
            Supplier<T> loader) {

        return get(
                cacheType,
                key,
                responseType,
                loader,
                result -> true
        );
    }

    // 진행 중인 요청의 결과 대기
    private <T> T await(
            CompletableFuture<Object> future,
            Class<T> responseType) {

        try {
            return responseType.cast(
                    future.get(WAIT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            );

        } catch (TimeoutException e) {
            log.warn("공유 요청 대기 시간 초과");
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);

        } catch (ExecutionException e) {
            Throwable cause = e.getCause();

            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            if (cause instanceof Error error) {
                throw error;
            }

            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }
    }

    // 캐시 유형 선택
    private Cache<ExternalCacheKey, Object> selectCache(CacheType cacheType) {
        return switch (cacheType) {
            case SHORT -> shortTermCache;
            case LONG -> longTermCache;
        };
    }

    // 진행 중인 요청 구분
    private record FlightKey(
            CacheType cacheType,
            ExternalCacheKey key
    ) {}
}