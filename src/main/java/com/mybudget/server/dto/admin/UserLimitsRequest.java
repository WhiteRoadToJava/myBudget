package com.mybudget.server.dto.admin;

import com.mybudget.server.util.Quotas;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.PositiveOrZero;

// An admin's limits for one user. An empty (null) value means the default.
public record UserLimitsRequest(
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer accounts,
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer categories,
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer schedules,
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer debts,
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer projects,
        @PositiveOrZero @Max(Quotas.MAX_LIMIT) Integer writesPerDay
) {
}