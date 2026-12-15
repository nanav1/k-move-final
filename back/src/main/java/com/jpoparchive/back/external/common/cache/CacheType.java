package com.jpoparchive.back.external.common.cache;

// 외부 API 캐시 보존 유형
public enum CacheType {
    SHORT,  // 검색 결과 등 비교적 자주 변경되는 데이터
    LONG    // 상세 정보 등 변경 빈도가 낮은 데이터
}