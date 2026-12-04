package com.mybudget.server.services.notification;

import com.mybudget.server.modules.enums.NotificationType;
import com.mybudget.server.modules.enums.ScheduleInterval;
import com.mybudget.server.modules.enums.TransactionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RemindersTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);

    @Test
    void theSubscriptionIsTold7And3And1DaysBeforeAndTheDayAfter() {
        assertEquals(Optional.of(NotificationType.SUBSCRIPTION_ENDING), Reminders.subscription(TODAY.plusDays(7), TODAY));
        assertEquals(Optional.of(NotificationType.SUBSCRIPTION_ENDING), Reminders.subscription(TODAY.plusDays(3), TODAY));
        assertEquals(Optional.of(NotificationType.SUBSCRIPTION_ENDING), Reminders.subscription(TODAY.plusDays(1), TODAY));
        assertEquals(Optional.of(NotificationType.SUBSCRIPTION_ENDED), Reminders.subscription(TODAY.minusDays(1), TODAY));
    }

    @Test
    void otherDaysAndNoSubscriptionAreQuiet() {
        assertTrue(Reminders.subscription(TODAY.plusDays(5), TODAY).isEmpty());
        assertTrue(Reminders.subscription(TODAY, TODAY).isEmpty());
        assertTrue(Reminders.subscription(TODAY.minusDays(2), TODAY).isEmpty());
        assertTrue(Reminders.subscription(null, TODAY).isEmpty());
    }

    @Test
    void tomorrowRemindersSkipDailySchedulesButNotDebtPayments() {
        assertFalse(Reminders.remindTomorrow(ScheduleInterval.DAILY, TransactionType.EXPENSE));
        assertTrue(Reminders.remindTomorrow(ScheduleInterval.MONTHLY, TransactionType.EXPENSE));
        assertTrue(Reminders.remindTomorrow(ScheduleInterval.WEEKLY, TransactionType.INCOMSE));
        assertTrue(Reminders.remindTomorrow(ScheduleInterval.DAILY, TransactionType.DEBT_PAYMENT));
    }

    @Test
    void oneKeyPerUserTypeSubjectAndDay() {
        assertEquals("u1|SCHEDULE_DONE|s9|2026-12-03", Reminders.key("u1", NotificationType.SCHEDULE_DONE, "s9", TODAY));
        assertEquals("u1|PASSWORD_CHANGED|-|2026-12-03", Reminders.key("u1", NotificationType.PASSWORD_CHANGED, null, TODAY));
    }
}