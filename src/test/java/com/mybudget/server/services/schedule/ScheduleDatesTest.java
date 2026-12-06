package com.mybudget.server.services.schedule;

import com.mybudget.server.modules.enums.ScheduleInterval;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScheduleDatesTest {

    private static LocalDateTime day(int y, int m, int d) {
        return LocalDate.of(y, m, d).atStartOfDay();
    }

    @Test
    void aMonthlyScheduleOnThe31stKeepsItsDay() {
        Integer anchor = ScheduleDates.anchorOf(day(2027, 1, 31));
        LocalDateTime feb = ScheduleDates.next(day(2027, 1, 31), ScheduleInterval.MONTHLY, anchor);
        assertEquals(day(2027, 2, 28), feb);
        LocalDateTime mar = ScheduleDates.next(feb, ScheduleInterval.MONTHLY, anchor);
        assertEquals(day(2027, 3, 31), mar);
        assertEquals(day(2027, 4, 30), ScheduleDates.next(mar, ScheduleInterval.MONTHLY, anchor));
    }

    @Test
    void anOldScheduleWithoutAnchorWorksAsBefore() {
        assertEquals(day(2027, 2, 28), ScheduleDates.next(day(2027, 1, 31), ScheduleInterval.MONTHLY, null));
        assertNull(ScheduleDates.anchorOf(null));
    }

    @Test
    void aYearlyScheduleOn29FebruaryComesBackInALeapYear() {
        Integer anchor = 29;
        LocalDateTime y2025 = ScheduleDates.next(day(2024, 2, 29), ScheduleInterval.YEARLY, anchor);
        assertEquals(day(2025, 2, 28), y2025);
        assertEquals(day(2028, 2, 29), ScheduleDates.next(day(2027, 2, 28), ScheduleInterval.YEARLY, anchor));
    }

    @Test
    void dailyAndWeekly() {
        assertEquals(day(2026, 12, 7), ScheduleDates.next(day(2026, 12, 6), ScheduleInterval.DAILY, 6));
        assertEquals(day(2026, 12, 13), ScheduleDates.next(day(2026, 12, 6), ScheduleInterval.WEEKLY, 6));
    }

    @Test
    void afterARunTheNextDateIsAfterToday() {
        LocalDate today = LocalDate.of(2026, 12, 6);
        // ran today: tomorrow
        assertEquals(day(2026, 12, 7), ScheduleDates.nextAfter(day(2026, 12, 6), ScheduleInterval.DAILY, 6, today));
        // the server was off 4 days: not once per missed day, straight to tomorrow
        assertEquals(day(2026, 12, 7), ScheduleDates.nextAfter(day(2026, 12, 2), ScheduleInterval.DAILY, 2, today));
        // a monthly one due on 30 Nov, run late on 6 Dec: 30 Dec
        assertEquals(day(2026, 12, 30), ScheduleDates.nextAfter(day(2026, 11, 30), ScheduleInterval.MONTHLY, 30, today));
    }
}
