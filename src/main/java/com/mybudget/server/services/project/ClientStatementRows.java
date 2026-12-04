package com.mybudget.server.services.project;

import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectSale;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// One client's lines in one project, oldest first: his sale lines (he owes more) and his
// payments (he owes less; a cancelled payment is left out, like in his numbers). A payment
// counts in the currency of the debt it settles. balance = what he owes after the line, per currency.
public final class ClientStatementRows {

    public record Row(LocalDate date, String kind, String description, double amount, String currency, double balance) {
        public boolean sale() {
            return "sale".equals(kind);
        }
    }

    private ClientStatementRows() {
    }

    public static List<Row> of(String clientId, List<ProjectSale> sales, List<Incomse> incomes, List<ProjectItem> items) {
        record Line(LocalDate date, int order, String kind, String description, double amount, String currency) {
        }
        List<Line> lines = new ArrayList<>();
        for (ProjectSale s : sales) {
            if (!clientId.equals(s.getClientId())) continue;
            lines.add(new Line(s.getDate(), 0, "sale", saleText(s, items), s.getAmount(), s.getCurrency()));
        }
        for (Incomse i : incomes) {
            if (!clientId.equals(i.getClientId()) || Boolean.TRUE.equals(i.getCancelled())) continue;
            double amount = i.getSettledAmount() == null ? i.getAmount() : i.getSettledAmount();
            String currency = i.getSettledCurrency() == null ? i.getCurrency() : i.getSettledCurrency();
            LocalDate date = i.getCreatedAt() == null ? null : i.getCreatedAt().toLocalDate();
            lines.add(new Line(date, 1, "payment", i.getDescription(), amount, currency));
        }
        // by day; on the same day the sale comes before its payment
        lines.sort(Comparator.comparing(Line::date, Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparingInt(Line::order));
        Map<String, Double> balances = new HashMap<>();
        List<Row> rows = new ArrayList<>();
        for (Line l : lines) {
            double balance = balances.getOrDefault(l.currency(), 0.0) + (l.order() == 0 ? l.amount() : -l.amount());
            balance = Math.round(balance * 100.0) / 100.0;
            balances.put(l.currency(), balance);
            rows.add(new Row(l.date(), l.kind(), l.description(), l.amount(), l.currency(), balance));
        }
        return rows;
    }

    // "Digging × 3.5" (+ the description), or the quick sale's description
    static String saleText(ProjectSale sale, List<ProjectItem> items) {
        ProjectItem item = sale.getItemId() == null || items == null ? null
                : items.stream().filter(i -> sale.getItemId().equals(i.getId())).findFirst().orElse(null);
        if (item == null) return sale.getDescription() == null ? "" : sale.getDescription();
        String quantity = sale.getQuantity() == Math.rint(sale.getQuantity())
                ? String.valueOf((long) sale.getQuantity()) : String.valueOf(Math.round(sale.getQuantity() * 100) / 100.0);
        String text = item.getName() + " × " + quantity;
        return sale.getDescription() == null ? text : text + " · " + sale.getDescription();
    }
}
