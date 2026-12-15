package com.jpoparchive.back.external.common.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Caffeine 캐시 생성
@Configuration
@EnableConfigurationProperties(ExternalCacheProperties.class)
public class ExternalCacheConfig {

    // 변경 빈도가 높은 데이터
    @Bean
    public Cache<ExternalCacheKey, Object> shortTermCache(
            ExternalCacheProperties properties) {

        return createCache(properties.getShortTerm());
    }

    // 변경 빈도가 낮은 데이터
    @Bean
    public Cache<ExternalCacheKey, Object> longTermCache(
            ExternalCacheProperties properties) {

        return createCache(properties.getLongTerm());
    }

    // 공통 캐시 생성, 만료 정책 적용
    private Cache<ExternalCacheKey, Object> createCache(
            ExternalCacheProperties.Policy policy) {

        return Caffeine.newBuilder()
                .maximumSize(policy.getMaximumSize())           // 최대 저장 항목 수 제한
                .expireAfterAccess(policy.getIdleTimeout())     // 미사용 데이터 만료
                .expireAfterWrite(policy.getMaxLifetime())      // 최대 보존 시간 제한
                .recordStats()                                  // 캐시 적중률 등 통계 수집
                .build();
    }
}