package com.mybudget.server.services.exchange;

import com.mybudget.server.dto.exchange.RateDayResponse;
import com.mybudget.server.modules.ExchangeRateDay;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateDaysTest {

    private static final LocalDate D1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate D2 = LocalDate.of(2026, 12, 2);

    private static ExchangeRateDay day(String from, String to, LocalDate day, double rate, int hour) {
        ExchangeRateDay r = new ExchangeRateDay();
        r.setFromCurrency(from);
        r.setToCurrency(to);
        r.setDay(day);
        r.setRate(rate);
        r.setUpdatedAt(day.atTime(hour, 0));
        return r;
    }

    @Test
    void givesTheDaysOldestFirstInTheDirectionAsked() {
        List<RateDayResponse> days = RateDays.of(List.of(
                day("USD", "SYP", D2, 13000, 9),
                day("USD", "SYP", D1, 12500, 9)), "USD", "SYP");
        assertEquals(List.of(new RateDayResponse(D1, 12500), new RateDayResponse(D2, 13000)), days);
    }

    @Test
    void turnsADaySavedTheOtherWayRound() {
        List<RateDayResponse> days = RateDays.of(List.of(day("SYP", "USD", D1, 0.0001, 9)), "USD", "SYP");
        assertEquals(1, days.size());
        assertEquals(10000.0, days.get(0).rate(), 1e-6);
    }

    @Test
    void keepsTheLaterOfTwoDirectionsOnOneDay() {
        List<RateDayResponse> days = RateDays.of(List.of(
                day("USD", "SYP", D1, 12500, 9),
                day("SYP", "USD", D1, 0.0001, 15)), "USD", "SYP");
        assertEquals(10000.0, days.get(0).rate(), 1e-6);
    }

    @Test
    void leavesOutOtherPairsAndBrokenRows() {
        ExchangeRateDay noDay = day("USD", "SYP", D1, 1, 9);
        noDay.setDay(null);
        List<RateDayResponse> days = RateDays.of(List.of(
                day("USD", "EUR", D1, 0.9, 9),
                day("USD", "SYP", D2, 0, 9),
                noDay), "USD", "SYP");
        assertEquals(List.of(), days);
    }

    @Test
    void looksBackNinetyDaysByDefaultAndAtMostAYear() {
        assertEquals(90, RateDays.days(null));
        assertEquals(1, RateDays.days(0));
        assertEquals(30, RateDays.days(30));
        assertEquals(366, RateDays.days(5000));
    }
}
