package com.jpoparchive.back.external.common.http;

import com.jpoparchive.back.common.exception.BusinessException;
import com.jpoparchive.back.common.exception.ErrorCode;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

// HTTP 응답 대기와 별개로 호출 간격을 제어
public final class RateLimiter {

    private final long intervalNanos;
    private final ReentrantLock lock = new ReentrantLock(true);

    private boolean hasIssuedPermit;
    private long lastPermitNanos;

    public RateLimiter(long intervalMillis) {
        if (intervalMillis <= 0) {
            throw new IllegalArgumentException("호출 간격은 0보다 커야 합니다.");
        }

        this.intervalNanos = TimeUnit.MILLISECONDS.toNanos(intervalMillis);
    }

    public void acquire(long deadlineNanos) throws InterruptedException {

        // 전체 제한 시간 내에 잠금 획득
        long remainingTime = deadlineNanos - System.nanoTime();

        if (remainingTime <= 0 || !lock.tryLock(remainingTime, TimeUnit.NANOSECONDS)) {
            throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
        }

        try {
            while (true) {
                long now = System.nanoTime();
                long remainingNanos = deadlineNanos - now;

                if (remainingNanos <= 0) {
                    throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
                }

                // 이전 호출 이후 필요한 대기 시간 계산
                long waitNanos = hasIssuedPermit
                        ? intervalNanos - (now - lastPermitNanos)
                        : 0;

                if (waitNanos <= 0) {
                    lastPermitNanos = now;
                    hasIssuedPermit = true;
                    return;
                }

                // 남은 제한 시간 내에 호출할 수 없다면 요청 종료
                if (waitNanos >= remainingNanos) {
                    throw new BusinessException(ErrorCode.SERVICE_UNAVAILABLE);
                }

                TimeUnit.NANOSECONDS.sleep(waitNanos);
            }
        } finally {
            lock.unlock();
        }
    }
}