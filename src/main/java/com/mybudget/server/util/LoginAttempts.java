package com.mybudget.server.util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

// Wrong passwords per email: after MAX_FAILURES within WINDOW_MS the email is locked until
// the oldest of them is WINDOW_MS old, whatever the IP. Stops guessing one account from many IPs.
// A correct password clears the count. Kept in memory, like the other limits.
public class LoginAttempts {

    public static final int MAX_FAILURES = 5;
    public static final long WINDOW_MS = 15 * 60_000;
    private static final int CLEANUP_THRESHOLD = 10_000;
    // from this many wrong passwords, the next try needs the CAPTCHA
    public static final int CAPTCHA_AFTER = 2;

    private final ConcurrentHashMap<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    // 0 when the email may try, else the seconds until it may
    public long retryAfter(String email, long nowMs) {
        Deque<Long> times = failures.get(key(email));
        if (times == null) return 0;
        synchronized (times) {
            drop(times, nowMs);
            if (times.size() < MAX_FAILURES) return 0;
            long waitMs = WINDOW_MS - (nowMs - times.peekFirst());
            return Math.max(1, (waitMs + 999) / 1000);
        }
    }


    // wrong passwords for this email in the last WINDOW_MS
    public int failures(String email, long nowMs) {
        Deque<Long> times = failures.get(key(email));
        if (times == null) return 0;
        synchronized (times) {
            drop(times, nowMs);
            return times.size();
        }
    }

    public boolean needsCaptcha(String email, long nowMs) {
        return failures(email, nowMs) >= CAPTCHA_AFTER;
    }


    public void failed(String email, long nowMs) {
        Deque<Long> times = failures.computeIfAbsent(key(email), k -> new ArrayDeque<>());
        synchronized (times) {
            drop(times, nowMs);
            times.addLast(nowMs);
            while (times.size() > MAX_FAILURES) times.pollFirst();
        }
        if (failures.size() > CLEANUP_THRESHOLD) {
            failures.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    drop(e.getValue(), nowMs);
                    return e.getValue().isEmpty();
                }
            });
        }
    }

    public void succeeded(String email) {
        failures.remove(key(email));
    }

    private static void drop(Deque<Long> times, long nowMs) {
        while (!times.isEmpty() && nowMs - times.peekFirst() >= WINDOW_MS) times.pollFirst();
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}