package com.jpoparchive.back.external.common.cache;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;

// 캐시 관리
@Slf4j
@Component
public class ExternalCacheManager {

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

    public <T> T get(
            CacheType cacheType,
            ExternalCacheKey key,
            Class<T> responseType,
            Supplier<T> loader,
            Predicate<T> cacheCondition) {

        Cache<ExternalCacheKey, Object> cache = selectCache(cacheType);

        // 캐시에 데이터가 있으면 외부 API를 호출하지 않고 즉시 반환
        Object cached = cache.getIfPresent(key);

        if (cached != null) {
            log.debug("캐시 적중: {}", key);
            return responseType.cast(cached);
        }

        // 캐시 유형까지 포함하여 진행 중인 요청을 구분
        FlightKey flightKey = new FlightKey(cacheType, key);

        CompletableFuture<Object> future = new CompletableFuture<>();

        // 동일한 요청이 등록되어 있지 않은 경우에만 신규 요청 등록
        CompletableFuture<Object> existing =
                inFlight.putIfAbsent(flightKey, future);

        // 이미 동일한 요청이 진행 중이면 해당 요청의 결과를 공유
        if (existing != null) {
            log.debug("진행 중인 요청 공유: {}", key);
            return await(existing, responseType);
        }

        try {

            // 중복된 API 호출을 방지하기 위한 이중 확인
            cached = cache.asMap().get(key);

            if (cached != null) {
                future.complete(cached);
                return responseType.cast(cached);
            }

            // 캐시 없으면 실제 외부 API 호출
            log.debug("외부 API 호출: {}", key);

            T result = loader.get();

            // 저장 조건을 충족하는 응답만 캐시에 저장
            if (result != null && cacheCondition.test(result)) {
                cache.put(key, result);
            }

            future.complete(result);

            return result;

        } catch (RuntimeException | Error e) {

            // API 호출 실패 시 대기 중인 요청에도 동일한 예외 전달
            future.completeExceptionally(e);
            throw e;

        } finally {

            // 처리 완료된 요청 제거
            inFlight.remove(flightKey, future);
        }
    }

    // 별도의 저장 조건이 필요하지 않은 외부 API 요청에 사용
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

    // 최초 요청의 처리가 완료될 때까지 대기한 후 결과 반환
    private <T> T await(
            CompletableFuture<Object> future,
            Class<T> responseType) {

        try {
            return responseType.cast(future.join());

        } catch (CompletionException e) {

            Throwable cause = e.getCause();

            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            if (cause instanceof Error error) {
                throw error;
            }

            throw e;
        }
    }

    // 요청 데이터의 보존 유형에 따라 사용할 캐시 선택
    private Cache<ExternalCacheKey, Object> selectCache(CacheType cacheType) {

        return switch (cacheType) {
            case SHORT -> shortTermCache;
            case LONG -> longTermCache;
        };
    }

    // 단기 캐시와 장기 캐시의 진행 중인 요청을 구분하기 위한 키
    private record FlightKey(
            CacheType cacheType,
            ExternalCacheKey key
    ) {}
}