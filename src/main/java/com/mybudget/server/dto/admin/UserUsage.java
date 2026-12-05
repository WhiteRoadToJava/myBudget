package com.mybudget.server.dto.admin;

import java.util.Map;

// How much one user has stored: the admin sees who fills the database.
// transactions = incomes + expenses + transfers + debt movements
// limits = the user's limit for each counted thing (their own, or the default)
public record UserUsage(
        String userId,
        String username,
        String name,
        boolean enabled,
        long accounts,
        long categories,
        long schedules,
        long debts,
        long transactions,
        long total,
        Map<String, Integer> limits
) {
    public static UserUsage of(String userId, String username, String name, boolean enabled,
                               long accounts, long categories, long schedules, long debts, long transactions) {
        return new UserUsage(userId, username, name, enabled, accounts, categories, schedules, debts,
                transactions, accounts + categories + schedules + debts + transactions, Map.of());
    }

    public UserUsage withLimits(Map<String, Integer> limits) {
        return new UserUsage(userId, username, name, enabled, accounts, categories, schedules, debts,
                transactions, total, limits);
    }
}