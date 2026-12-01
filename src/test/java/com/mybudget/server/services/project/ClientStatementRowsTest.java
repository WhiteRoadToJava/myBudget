package com.mybudget.server.services.project;

import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectSale;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientStatementRowsTest {

    private final ProjectItem hour = new ProjectItem("h", "Digging", "HOUR", null, "SEK", 450.0, false);

    private ProjectSale sale(String client, String day, String itemId, double quantity, double amount, String description) {
        ProjectSale s = new ProjectSale();
        s.setClientId(client);
        s.setDate(LocalDate.parse(day));
        s.setItemId(itemId);
        s.setQuantity(quantity);
        s.setAmount(amount);
        s.setCurrency("SEK");
        s.setDescription(description);
        return s;
    }

    private Incomse payment(String client, String day, double amount, String currency, Double settled, Boolean cancelled) {
        Incomse i = new Incomse();
        i.setClientId(client);
        i.setCreatedAt(LocalDateTime.parse(day + "T10:00"));
        i.setAmount(amount);
        i.setCurrency(currency);
        if (settled != null) {
            i.setSettledAmount(settled);
            i.setSettledCurrency("SEK");
        }
        i.setCancelled(cancelled);
        return i;
    }

    @Test
    void salesAndPaymentsWithTheBalanceAfterEachLine() {
        List<ClientStatementRows.Row> rows = ClientStatementRows.of("c1",
                List.of(sale("c1", "2026-11-25", null, 1, 1800, "Levelling"),
                        sale("c1", "2026-11-20", "h", 10, 4500, null),
                        sale("c2", "2026-11-20", null, 1, 99, "Other client")),
                List.of(payment("c1", "2026-11-22", 4500, "SEK", null, null),
                        payment("c1", "2026-11-26", 40, "EUR", 450.0, null),
                        payment("c1", "2026-11-23", 1000, "SEK", null, true)),
                List.of(hour));
        assertEquals(4, rows.size());
        assertEquals("Digging × 10", rows.get(0).description());
        assertEquals(4500, rows.get(0).balance());
        assertEquals("payment", rows.get(1).kind());
        assertEquals(0, rows.get(1).balance());
        assertEquals(1800, rows.get(2).balance());
        assertEquals(450, rows.get(3).amount());
        assertEquals("SEK", rows.get(3).currency());
        assertEquals(1350, rows.get(3).balance());
    }

    @Test
    void theReportHasTheSameWordsInEveryLanguage() {
        Map<String, String> ar = ProjectReportTexts.of("ar");
        assertEquals(ar.keySet(), ProjectReportTexts.of("en").keySet());
        assertEquals(ar.keySet(), ProjectReportTexts.of("sv").keySet());
        assertEquals("ساعة", ProjectReportTexts.unit("ar", "HOUR"));
        assertEquals("", ProjectReportTexts.unit("en", "OTHER"));
    }
}
