package com.jpoparchive.back.member.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.jpoparchive.back.common.exception.ErrorCode;
import com.jpoparchive.back.common.security.SecurityExceptionHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

// 회원 인증 요청 횟수 제한
@RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final SecurityExceptionHandler securityExceptionHandler;

    // API별 요청 제한 정책
    private static final Map<String, RequestLimit> LIMITS = Map.of(
            "/api/auth/signup",
            new RequestLimit(15, Duration.ofHours(1)),

            "/api/auth/resend-verification",
            new RequestLimit(20, Duration.ofHours(1)),

            "/api/auth/verify-email",
            new RequestLimit(30, Duration.ofMinutes(5)),

            "/api/auth/login",
            new RequestLimit(15, Duration.ofMinutes(5))

    );

    // IP 및 API별 요청 기록
    private final Cache<RequestKey, RequestWindow> requestCache =
            Caffeine.newBuilder()
                    .maximumSize(50_000)
                    .expireAfterAccess(Duration.ofHours(1))
                    .build();


    // 인증 요청 횟수 검증
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // 요청 제한 대상 확인
        String path = request.getServletPath();

        RequestLimit limit = LIMITS.get(path);

        if (!"POST".equals(request.getMethod()) || limit == null) {
            filterChain.doFilter(request, response);
            return;
        }

        // 요청 IP 확인
        String ip = request.getRemoteAddr();

        RequestKey key = new RequestKey(ip, path);

        // 요청 횟수 갱신
        RequestWindow window = requestCache.asMap()
                .compute(key, (k, previous) -> {

                    long now = System.nanoTime();

                    // 최초 요청 또는 제한 시간 경과
                    if (previous == null
                            || now - previous.startedAt()
                            >= limit.duration().toNanos()) {

                        return new RequestWindow(now, 1);
                    }

                    // 기존 요청 횟수 증가
                    return new RequestWindow(
                            previous.startedAt(),
                            Math.min(
                                    previous.count() + 1,
                                    limit.maxRequests() + 1
                            )
                    );
                });

        // 최대 요청 횟수 초과
        if (window.count() > limit.maxRequests()) {

            securityExceptionHandler.writeErrorResponse(
                    response,
                    ErrorCode.TOO_MANY_REQUESTS
            );

            return;
        }

        // 정상 요청 처리
        filterChain.doFilter(request, response);
    }


    // 요청 제한 정책
    private record RequestLimit(
            int maxRequests,
            Duration duration
    ) {}

    // 요청 식별 정보
    private record RequestKey(
            String ip,
            String path
    ) {}

    // 요청 기록
    private record RequestWindow(
            long startedAt,
            int count
    ) {}
}