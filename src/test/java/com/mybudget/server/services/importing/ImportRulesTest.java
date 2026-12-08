package com.mybudget.server.services.importing;

import com.mybudget.server.dto.importing.ImportError;
import com.mybudget.server.dto.importing.ImportRow;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ImportRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);
    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 1, 10, 30);
    private static final ImportRules.Known KNOWN = new ImportRules.Known(
            Map.of("a1", List.of("SEK", "USD")), Set.of("1"), Set.of("7"), TODAY);

    private static ImportRow row(String type, String account, String currency, Double amount, String category, LocalDateTime date) {
        return new ImportRow(type, account, currency, amount, category, "Food", date);
    }

    private static String problem(ImportRow row) {
        List<ImportError> errors = ImportRules.errors(List.of(row), KNOWN);
        return errors.isEmpty() ? null : errors.get(0).code();
    }

    @Test
    void acceptsGoodRows() {
        assertNull(problem(row("expense", "a1", "usd", 12.5, "7", DAY)));
        assertNull(problem(row("incomse", "a1", null, 100.0, null, DAY)));
        assertNull(problem(row("incomse", "a1", "", 1.0, "", TODAY.atTime(23, 0))));
    }

    @Test
    void namesWhatIsWrong() {
        assertEquals("TYPE", problem(row("in-transfer", "a1", null, 1.0, null, DAY)));
        assertEquals("ACCOUNT", problem(row("expense", "other", null, 1.0, null, DAY)));
        assertEquals("CURRENCY", problem(row("expense", "a1", "EUR", 1.0, null, DAY)));
        assertEquals("AMOUNT", problem(row("expense", "a1", null, -5.0, null, DAY)));
        assertEquals("AMOUNT", problem(row("expense", "a1", null, 0.0, null, DAY)));
        assertEquals("DATE", problem(row("expense", "a1", null, 1.0, null, null)));
        assertEquals("FUTURE", problem(row("expense", "a1", null, 1.0, null, TODAY.plusDays(1).atStartOfDay())));
        // an income category is not an expense category
        assertEquals("CATEGORY", problem(row("expense", "a1", null, 1.0, "1", DAY)));
        assertEquals("DESCRIPTION", problem(new ImportRow("expense", "a1", null, 1.0, null, "x".repeat(501), DAY)));
    }

    @Test
    void givesEveryRowItsProblem() {
        List<ImportError> errors = ImportRules.errors(List.of(
                row("expense", "a1", null, 1.0, null, DAY),
                row("expense", "a1", null, null, null, DAY),
                row("expense", "x", null, 1.0, null, DAY)), KNOWN);
        assertEquals(List.of(new ImportError(1, "AMOUNT"), new ImportError(2, "ACCOUNT")), errors);
    }

    @Test
    void theAccountsFirstCurrencyWhenTheFileHasNone() {
        assertEquals("SEK", ImportRules.currencyOf(row("expense", "a1", null, 1.0, null, DAY), List.of("SEK", "USD")));
        assertEquals("USD", ImportRules.currencyOf(row("expense", "a1", " usd ", 1.0, null, DAY), List.of("SEK", "USD")));
        assertNull(ImportRules.currencyOf(row("expense", "a1", "EUR", 1.0, null, DAY), List.of("SEK", "USD")));
    }

    @Test
    void sameRowIgnoresTimeCaseAndSpaces() {
        String a = ImportRules.key("expense", "a1", "sek", 12.5, DAY, " Food  shop ");
        String b = ImportRules.key("expense", "a1", "SEK", 12.50, DAY.withHour(18), "food shop");
        assertEquals(a, b);
        assertNotEquals(a, ImportRules.key("incomse", "a1", "SEK", 12.5, DAY, "food shop"));
        assertNotEquals(a, ImportRules.key("expense", "a1", "SEK", 12.5, DAY.plusDays(1), "food shop"));
    }

    @Test
    void eachSavedRowMatchesOneRowOfTheFile() {
        assertEquals(List.of(0), ImportRules.duplicates(List.of("k", "k", "z"), List.of("k")));
        assertEquals(List.of(0, 1), ImportRules.duplicates(List.of("k", "k"), List.of("k", "k", "k")));
        assertEquals(List.of(), ImportRules.duplicates(java.util.Arrays.asList(null, "z"), List.of("k")));
    }
}
