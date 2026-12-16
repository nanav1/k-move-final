package com.jpoparchive.back.external.common.cache;

// 복합 캐시 키
public record ExternalCacheKey(
        String provider,    // 외부 API 제공자
        String type,        // 요청 종류
        String identifier   // 요청 식별값
) {}