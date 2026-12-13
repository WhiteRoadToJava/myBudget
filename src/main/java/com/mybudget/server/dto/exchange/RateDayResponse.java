package com.mybudget.server.dto.exchange;

import java.time.LocalDate;

// the rate of the pair asked for on one day (1 from = rate to)
public record RateDayResponse(LocalDate day, double rate) {
}
