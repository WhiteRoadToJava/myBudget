package com.mybudget.server.dto.admin;

import java.util.Map;

// One user's limits for the admin page. Each map is keyed by the limit's name
// (accounts, categories, schedules, debts, projects, writesPerDay):
// defaults = everyone's limit, own = what an admin set (null = none), max = the one that counts,
// used = how many the user has now (writesPerDay has no count here)
public record UserLimitsResponse(
        String userId,
        Map<String, Integer> defaults,
        Map<String, Integer> own,
        Map<String, Integer> max,
        Map<String, Long> used
) {
}