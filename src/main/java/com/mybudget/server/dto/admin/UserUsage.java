package com.mybudget.server.dto.admin;

// How much one user has stored: the admin sees who fills the database.
// transactions = incomes + expenses + transfers + debt movements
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
        long total
) {
    public static UserUsage of(String userId, String username, String name, boolean enabled,
                               long accounts, long categories, long schedules, long debts, long transactions) {
        return new UserUsage(userId, username, name, enabled, accounts, categories, schedules, debts,
                transactions, accounts + categories + schedules + debts + transactions);
    }
}