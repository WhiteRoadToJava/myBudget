package com.mybudget.server.util;

import com.mybudget.server.exeptions.QuotaExceededException;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.UserLimits;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

// The most of each thing one user may have, archived and hidden ones included.
// Far above real use; a user who fills the database with a script stops here.
// An admin can give one user other limits (User.limits); the rest keep these defaults.
public final class Quotas {

    public static final int ACCOUNTS = 50;
    public static final int CATEGORIES = 100;
    public static final int SCHEDULES = 100;
    public static final int DEBTS = 200;
    public static final int PROJECTS = 50;
    // sale lines in one project
    public static final int SALES = 5000;
    // settlements between the partners of one project
    public static final int SETTLEMENTS = 1000;

    // the highest limit an admin can give (a mistake like 1000000 is refused)
    public static final int MAX_LIMIT = 100_000;

    // the limits an admin can change: name -> default, and where the user's own value is
    public static final Map<String, Integer> DEFAULTS = new LinkedHashMap<>();
    private static final Map<String, Function<UserLimits, Integer>> OWN = new LinkedHashMap<>();

    static {
        add("accounts", ACCOUNTS, UserLimits::getAccounts);
        add("categories", CATEGORIES, UserLimits::getCategories);
        add("schedules", SCHEDULES, UserLimits::getSchedules);
        add("debts", DEBTS, UserLimits::getDebts);
        add("projects", PROJECTS, UserLimits::getProjects);
        add("writesPerDay", WriteLimits.PER_DAY, UserLimits::getWritesPerDay);
    }

    private Quotas() {
    }

    private static void add(String what, int max, Function<UserLimits, Integer> own) {
        DEFAULTS.put(what, max);
        OWN.put(what, own);
    }

    // the user's limit for `what`: the admin's value if there is one, otherwise the default
    public static int max(User user, String what) {
        Integer fallback = DEFAULTS.get(what);
        if (fallback == null) throw new IllegalArgumentException("Unknown limit: " + what);
        UserLimits limits = user == null ? null : user.getLimits();
        Integer own = limits == null ? null : OWN.get(what).apply(limits);
        return own != null ? own : fallback;
    }

    // `count` is how many the user has now, before the new one; throws when there is no room
    public static void check(User user, String what, long count) {
        checkRoom(what, count, max(user, what));
    }

    public static void checkRoom(String what, long count, int max) {
        if (count >= max) {
            throw new QuotaExceededException(what, max);
        }
    }
}