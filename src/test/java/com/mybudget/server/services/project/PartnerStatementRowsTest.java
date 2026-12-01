package com.mybudget.server.services.project;

import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.modules.enums.PartnerRole;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PartnerStatementRowsTest {

    private static LocalDateTime day(int d) {
        return LocalDateTime.of(2026, 11, d, 10, 0);
    }

    private static Transfer transfer(String partner, PartnerRole role, int d, double sent, double received) {
        Transfer t = new Transfer();
        t.setPartnerId(partner);
        t.setPartnerRole(role);
        t.setCreatedAt(day(d));
        t.setAmountSent(sent);
        t.setAmountReceived(received);
        t.setSourceCurrency("USD");
        t.setDestinationCurrency("USD");
        return t;
    }

    @Test
    void hisLinesOldestFirst() {
        Expense seeds = new Expense();
        seeds.setPartnerId("a");
        seeds.setAmount(500);
        seeds.setCurrency("USD");
        seeds.setCreatedAt(day(5));
        Incomse other = new Incomse();
        other.setPartnerId("k");
        other.setAmount(100);
        other.setCurrency("USD");
        other.setCreatedAt(day(1));

        List<PartnerStatementRows.Row> rows = PartnerStatementRows.of("a", List.of(other), List.of(seeds), List.of(
                transfer("a", PartnerRole.DISTRIBUTION, 20, 4100, 4000),
                transfer("a", PartnerRole.CAPITAL, 2, 3000, 2950)));

        assertEquals(List.of("capital", "costPaid", "received"), rows.stream().map(PartnerStatementRows.Row::kind).toList());
        assertEquals(3000, rows.get(0).amount());   // capital: what he sent
        assertEquals(4000, rows.get(2).amount());   // distribution: what he got
        assertTrue(rows.get(1).capital());
    }

    @Test
    void cancelledLinesAreLeftOut() {
        Transfer cancelled = transfer("a", PartnerRole.CAPITAL, 3, 1000, 1000);
        cancelled.setCancelled(true);
        assertTrue(PartnerStatementRows.of("a", List.of(), List.of(), List.of(cancelled)).isEmpty());
    }
}