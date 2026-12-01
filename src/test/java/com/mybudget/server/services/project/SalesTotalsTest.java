package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.dto.project.SalesTotal;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesTotalsTest {

    @Test
    void noSalesNoLines() {
        assertTrue(SalesTotals.of(List.of(), List.of(),
                List.of(new ProjectTotal("SEK", 100, 50, 50))).isEmpty());
    }

    @Test
    void salesPaidOwedAndTheProfitCountingWhatIsOwed() {
        List<SalesTotal> result = SalesTotals.of(
                List.of(new ClientBalances.Sold("c1", "SEK", 1000), new ClientBalances.Sold("c2", "SEK", 500)),
                List.of(new ClientBalances.Paid("c1", "SEK", 600, false),
                        new ClientBalances.Paid("c2", "SEK", 500, true)),
                List.of(new ProjectTotal("SEK", 600, 400, 200)));
        assertEquals(1, result.size());
        SalesTotal sek = result.get(0);
        assertEquals(1500, sek.sales());
        assertEquals(600, sek.paid());
        assertEquals(900, sek.owed());
        assertEquals(1100, sek.salesProfit());
    }

    @Test
    void aCurrencyWithOnlyCostsShowsTheLoss() {
        List<SalesTotal> result = SalesTotals.of(
                List.of(new ClientBalances.Sold("c1", "SEK", 100)), List.of(),
                List.of(new ProjectTotal("USD", 0, 30, -30)));
        assertEquals(2, result.size());
        assertEquals("USD", result.get(1).currency());
        assertEquals(-30, result.get(1).salesProfit());
    }
}
