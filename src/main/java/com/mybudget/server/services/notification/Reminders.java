package com.mybudget.server.services.notification;

import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.enums.ScheduleInterval;
import com.mybudget.server.modules.enums.TransactionType;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;

// When the daily job tells the user something. Pure rules, no database.
public final class Reminders {

    // days before the end of the subscription when the user is told
    public static final Set<Long> ENDING_DAYS = Set.of(7L, 3L, 1L);

    private Reminders() {
    }

    // end = the last day with full access (null = no subscription, nothing to tell)
    public static Optional<NotificationType> subscription(LocalDate end, LocalDate today) {
        if (end == null) return Optional.empty();
        long daysLeft = ChronoUnit.DAYS.between(today, end);
        if (ENDING_DAYS.contains(daysLeft)) return Optional.of(NotificationType.SUBSCRIPTION_ENDING);
        if (daysLeft == -1) return Optional.of(NotificationType.SUBSCRIPTION_ENDED);
        return Optional.empty();
    }

    // a reminder the day before: not for daily schedules (they would remind every day),
    // always for a debt payment
    public static boolean remindTomorrow(ScheduleInterval interval, TransactionType type) {
        if (type == TransactionType.DEBT_PAYMENT) return true;
        return interval != null && interval != ScheduleInterval.DAILY;
    }

    // the unique key: once per user, type and subject a day
    public static String key(String userId, NotificationType type, String subject, LocalDate day) {
        return userId + "|" + type + "|" + (subject == null ? "-" : subject) + "|" + day;
    }
}