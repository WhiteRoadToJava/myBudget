package com.mybudget.server.services.admin;

import com.mybudget.server.dto.admin.UserUsage;

import java.util.Comparator;
import java.util.List;

// Puts the users with the most records first.
public final class UsageRanking {

    public static final int MAX_SIZE = 100;

    private UsageRanking() {
    }

    // most records first; the same total: by email, so the order does not jump
    public static List<UserUsage> top(List<UserUsage> all, int size) {
        int limit = Math.max(1, Math.min(size, MAX_SIZE));
        return all.stream()
                .sorted(Comparator.comparingLong(UserUsage::total).reversed()
                        .thenComparing(u -> u.username() == null ? "" : u.username()))
                .limit(limit)
                .toList();
    }
}