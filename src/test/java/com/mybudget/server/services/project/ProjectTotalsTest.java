package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ProjectTotal;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectTotalsTest {

    private static ProjectTotals.Flow flow(String currency, double amount) {
        return new ProjectTotals.Flow(currency, amount, false);
    }

    @Test
    void inOutAndProfitPerCurrency() {
        List<ProjectTotal> totals = ProjectTotals.of(List.of(
                flow("USD", -2500),   // the car
                flow("USD", -300.5),  // repairs
                flow("USD", 3200),    // sold
                flow("SEK", -450)));  // papers, paid in SEK
        assertEquals(List.of(
                new ProjectTotal("USD", 3200, 2800.5, 399.5),
                new ProjectTotal("SEK", 0, 450, -450)), totals);
    }

    @Test
    void cancelledRowsAndEmptyFeesCountForNothing() {
        List<ProjectTotal> totals = ProjectTotals.of(List.of(
                flow("EUR", -100),
                new ProjectTotals.Flow("EUR", -999, true),
                flow("EUR", 0),
                flow(null, 0)));
        assertEquals(List.of(new ProjectTotal("EUR", 0, 100, -100)), totals);
    }

    @Test
    void noRowsNoTotals() {
        assertTrue(ProjectTotals.of(List.of()).isEmpty());
    }

    @Test
    void centsAreRounded() {
        List<ProjectTotal> totals = ProjectTotals.of(List.of(flow("USD", 0.1), flow("USD", 0.2)));
        assertEquals(0.3, totals.get(0).moneyIn());
    }
}
