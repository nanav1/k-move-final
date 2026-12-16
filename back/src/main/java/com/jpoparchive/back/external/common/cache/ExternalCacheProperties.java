package com.jpoparchive.back.external.common.cache;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// 캐시 설정 관리
@Getter
@Setter
@ConfigurationProperties(prefix = "external.cache")
public class ExternalCacheProperties {

    // 단기 캐시 기본 설정
    private Policy shortTerm = new Policy(
            500,
            Duration.ofHours(2),
            Duration.ofHours(5)
    );

    // 장기 캐시 기본 설정
    private Policy longTerm = new Policy(
            1000,
            Duration.ofHours(12),
            Duration.ofHours(48)
    );

    // 캐시 유형별 용량, 만료 정책
    @Getter
    @Setter
    public static class Policy {

        private long maximumSize;       // 최대 저장 항목 수
        private Duration idleTimeout;   // 마지막 접근 이후 만료 시간
        private Duration maxLifetime;   // 마지막 저장 이후 최대 보존 시간

        public Policy(
                long maximumSize,
                Duration idleTimeout,
                Duration maxLifetime) {

            this.maximumSize = maximumSize;
            this.idleTimeout = idleTimeout;
            this.maxLifetime = maxLifetime;
        }
    }
}