package com.mybudget.server.services.project;

import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.modules.enums.PartnerRole;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// A partner's lines in one project, oldest first, cancelled rows left out (like his numbers):
// kind = "capital" (transfer he put in), "costPaid" (a cost he paid himself),
//        "received" (transfer paid to him), "incomeTaken" (money he took himself)
public final class PartnerStatementRows {

    public record Row(LocalDateTime date, String kind, String description, double amount, String currency) {
        public boolean capital() {
            return "capital".equals(kind) || "costPaid".equals(kind);
        }
    }

    private PartnerStatementRows() {
    }

    public static List<Row> of(String partnerId, List<Incomse> incomes, List<Expense> expenses, List<Transfer> transfers) {
        List<Row> rows = new ArrayList<>();
        for (Incomse i : incomes) {
            if (partnerId.equals(i.getPartnerId()) && !Boolean.TRUE.equals(i.getCancelled())) {
                rows.add(new Row(i.getCreatedAt(), "incomeTaken", i.getDescription(), i.getAmount(), i.getCurrency()));
            }
        }
        for (Expense e : expenses) {
            if (partnerId.equals(e.getPartnerId()) && !Boolean.TRUE.equals(e.getCancelled())) {
                rows.add(new Row(e.getCreatedAt(), "costPaid", e.getDescription(), e.getAmount(), e.getCurrency()));
            }
        }
        for (Transfer t : transfers) {
            if (!partnerId.equals(t.getPartnerId()) || Boolean.TRUE.equals(t.getCancelled())) continue;
            if (t.getPartnerRole() == PartnerRole.CAPITAL) {
                rows.add(new Row(t.getCreatedAt(), "capital", t.getDescription(),
                        t.getAmountSent() == null ? 0 : t.getAmountSent(), t.getSourceCurrency()));
            } else if (t.getPartnerRole() == PartnerRole.DISTRIBUTION) {
                rows.add(new Row(t.getCreatedAt(), "received", t.getDescription(),
                        t.getAmountReceived(), t.getDestinationCurrency()));
            }
        }
        rows.sort(Comparator.comparing(Row::date, Comparator.nullsFirst(Comparator.naturalOrder())));
        return rows;
    }
}