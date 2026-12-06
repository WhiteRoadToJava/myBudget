package com.mybudget.server.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class WriteLimits {

    public static final int PER_MINUTE = 30;
    public static final int PER_DAY = 1000;

    private static final long MINUTE = 60_000;
    private static final long SECONDS_IN_DAY = 24 * 60 * 60;

    private final SlidingWindowLimiter perMinute = new SlidingWindowLimiter();
    private final ConcurrentHashMap<String, AtomicInteger> perDay = new ConcurrentHashMap<>();
    private volatile LocalDate today = null;

    public long tryWrite(String user, long nowMs) {
        return tryWrite(user, nowMs, PER_DAY);
    }

    // dayLimit: this user's writes a day (an admin can give a user another limit)
    public long tryWrite(String user, long nowMs, int dayLimit) {
        LocalDate day = Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).toLocalDate();
        if (!day.equals(today)){
            today = day;
            String suffix = "|" + day;
            perDay.keySet().removeIf(key -> !key.endsWith(suffix));
        }

        AtomicInteger count = perDay.computeIfAbsent(user + "|" + day, k -> new AtomicInteger());
        if (count.get() >= dayLimit) {
            long secondsLeft = SECONDS_IN_DAY - (nowMs / 1000) % SECONDS_IN_DAY;
            return Math.max(1, secondsLeft);
        }

        long wait = perMinute.tryAcquire(user, PER_MINUTE, MINUTE, nowMs);
        if (wait > 0) return wait;

        count.incrementAndGet();
        return 0;
    }
}
