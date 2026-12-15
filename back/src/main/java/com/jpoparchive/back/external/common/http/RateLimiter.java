package com.jpoparchive.back.external.common.http;

import java.util.concurrent.TimeUnit;

/** Spaces permit grants using a monotonic clock; does not lock HTTP execution. */
public final class RateLimiter {

    private final long intervalNanos;
    private boolean issued;
    private long lastPermitNanos;

    public RateLimiter(long intervalMillis) {
        if (intervalMillis <= 0) {
            throw new IllegalArgumentException("intervalMillis must be positive");
        }
        this.intervalNanos = TimeUnit.MILLISECONDS.toNanos(intervalMillis);
    }

    public synchronized void acquire() throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        while (issued) {
            long remaining = intervalNanos - (System.nanoTime() - lastPermitNanos);
            if (remaining <= 0) {
                break;
            }
            TimeUnit.NANOSECONDS.sleep(remaining);
        }
        lastPermitNanos = System.nanoTime();
        issued = true;
    }
}
