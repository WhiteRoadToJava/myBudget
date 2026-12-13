package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SettlementRequest;
import com.mybudget.server.modules.project.ProjectSettlement;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SettlementRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final Set<String> PARTNERS = Set.of("a", "b");

    private static SettlementRequest request(String from, String to, Double amount, String currency) {
        SettlementRequest r = new SettlementRequest();
        r.setFromPartnerId(from);
        r.setToPartnerId(to);
        r.setAmount(amount);
        r.setCurrency(currency);
        return r;
    }

    private static ProjectSettlement fill(SettlementRequest r) {
        ProjectSettlement s = new ProjectSettlement();
        SettlementRules.fill(s, r, PARTNERS, TODAY);
        return s;
    }

    @Test
    void fillsASettlement() {
        SettlementRequest r = request(" a ", "b", 13425.004, "sek");
        r.setNote("  cash  ");
        r.setTransferId(" ");
        ProjectSettlement s = fill(r);
        assertEquals("a", s.getFromPartnerId());
        assertEquals("b", s.getToPartnerId());
        assertEquals(13425.0, s.getAmount());
        assertEquals("SEK", s.getCurrency());
        assertEquals(TODAY, s.getDate());
        assertEquals("cash", s.getNote());
        assertNull(s.getTransferId());
    }

    @Test
    void keepsAnEarlierDateAndTheTransfer() {
        SettlementRequest r = request("b", "a", 10.0, "USD");
        r.setDate(TODAY.minusDays(3));
        r.setTransferId("t1");
        ProjectSettlement s = fill(r);
        assertEquals(TODAY.minusDays(3), s.getDate());
        assertEquals("t1", s.getTransferId());
    }

    @Test
    void needsTwoDifferentPartnersOfTheProject() {
        assertThrows(IllegalArgumentException.class, () -> fill(request(null, "b", 1.0, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", " ", 1.0, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "a", 1.0, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "x", 1.0, "SEK")));
    }

    @Test
    void needsAnAmountAboveZero() {
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", null, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", 0.0, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", -5.0, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", 0.001, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", Double.NaN, "SEK")));
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", 2e12, "SEK")));
    }

    @Test
    void needsACurrencyADayNotInTheFutureAndAShortNote() {
        assertThrows(IllegalArgumentException.class, () -> fill(request("a", "b", 1.0, " ")));
        SettlementRequest future = request("a", "b", 1.0, "SEK");
        future.setDate(TODAY.plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> fill(future));
        SettlementRequest longNote = request("a", "b", 1.0, "SEK");
        longNote.setNote("x".repeat(501));
        assertThrows(IllegalArgumentException.class, () -> fill(longNote));
    }
}
