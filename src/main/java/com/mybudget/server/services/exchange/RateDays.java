package com.mybudget.server.services.exchange;

import com.mybudget.server.dto.exchange.RateDayResponse;
import com.mybudget.server.modules.ExchangeRateDay;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// The daily rates of a pair in the direction asked for, oldest day first.
// A day saved the other way round (SYP -> USD for USD -> SYP) is turned (1 / rate);
// when a day has both directions, the later one wins.
public final class RateDays {

    public static final int MAX_DAYS = 366;

    private RateDays() {
    }

    public static List<RateDayResponse> of(List<ExchangeRateDay> rows, String from, String to) {
        Map<LocalDate, ExchangeRateDay> latest = new TreeMap<>();
        for (ExchangeRateDay row : rows) {
            boolean direct = from.equals(row.getFromCurrency()) && to.equals(row.getToCurrency());
            boolean turned = to.equals(row.getFromCurrency()) && from.equals(row.getToCurrency());
            if ((!direct && !turned) || row.getRate() <= 0 || row.getDay() == null) continue;
            latest.merge(row.getDay(), row, (a, b) -> later(a, b));
        }
        List<RateDayResponse> days = new ArrayList<>();
        for (ExchangeRateDay row : latest.values()) {
            boolean direct = from.equals(row.getFromCurrency());
            days.add(new RateDayResponse(row.getDay(), direct ? row.getRate() : 1.0 / row.getRate()));
        }
        return days;
    }

    // how many days back to look: 90 by default, at least 1, at most a year
    public static int days(Integer asked) {
        if (asked == null) return 90;
        return Math.max(1, Math.min(MAX_DAYS, asked));
    }

    private static ExchangeRateDay later(ExchangeRateDay a, ExchangeRateDay b) {
        Comparator<ExchangeRateDay> byTime = Comparator.comparing(
                r -> r.getUpdatedAt() == null ? LocalDateTime.MIN : r.getUpdatedAt());
        return byTime.compare(a, b) >= 0 ? a : b;
    }
}
