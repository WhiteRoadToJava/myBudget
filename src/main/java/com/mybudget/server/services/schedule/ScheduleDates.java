package com.mybudget.server.services.schedule;

import com.mybudget.server.modules.enums.ScheduleInterval;

import java.time.LocalDate;
import java.time.LocalDateTime;

// The dates of a schedule. Pure rules, no database.
// anchorDay: the day of the month the schedule was set to (31 = the last day of a short month),
// so a monthly schedule on the 31st runs on 28 Feb and on 31 Mar again, not on the 28th forever.
public final class ScheduleDates {

    // a schedule that missed many years still ends; far more than any real gap
    private static final int MAX_STEPS = 100_000;

    private ScheduleDates() {
    }

    // the day to keep for monthly and yearly schedules
    public static Integer anchorOf(LocalDateTime date) {
        return date == null ? null : date.getDayOfMonth();
    }

    // the date one interval after `current`
    public static LocalDateTime next(LocalDateTime current, ScheduleInterval interval, Integer anchorDay) {
        return switch (interval) {
            case DAILY -> current.plusDays(1);
            case WEEKLY -> current.plusWeeks(1);
            case MONTHLY -> onAnchor(current.plusMonths(1), anchorDay);
            case YEARLY -> onAnchor(current.plusYears(1), anchorDay);
        };
    }

    // the first date after `today`: after a run, or when the server missed some days,
    // the schedule goes to its next date in the future (a missed day is not run again)
    public static LocalDateTime nextAfter(LocalDateTime current, ScheduleInterval interval, Integer anchorDay,
                                          LocalDate today) {
        LocalDateTime next = next(current, interval, anchorDay);
        for (int i = 0; i < MAX_STEPS && !next.toLocalDate().isAfter(today); i++) {
            next = next(next, interval, anchorDay);
        }
        return next;
    }

    // the anchor day in this month, or the month's last day when it is shorter
    private static LocalDateTime onAnchor(LocalDateTime date, Integer anchorDay) {
        if (anchorDay == null) return date;
        int last = date.toLocalDate().lengthOfMonth();
        return date.withDayOfMonth(Math.min(anchorDay, last));
    }
}
