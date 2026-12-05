package com.mybudget.server.modules;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// One user's own limits, set by an admin. null = the default of Quotas (or WriteLimits.PER_DAY),
// so a user without UserLimits has the same limits as everyone.
@Getter
@Setter
@NoArgsConstructor
public class UserLimits {
    private Integer accounts;
    private Integer categories;
    private Integer schedules;
    private Integer debts;
    private Integer projects;
    // writes (new, changed or deleted records) in one day
    private Integer writesPerDay;
}