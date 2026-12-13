package com.mybudget.server.services.project;

import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.services.transactions.Cancellation;
import com.mybudget.server.util.images.ImageFiles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

// The receipt photos of a project's rows, oldest first, for the "with receipts" PDFs.
// partnerId: only that partner's rows (his statement), or null for all (the project report).
// Cancelled rows are left out: they count for nothing.
public final class ProjectReceipts {

    // kind: "income", "expense" or "transfer"
    public record Receipt(LocalDateTime date, String kind, String description, double amount,
                          String currency, String partnerId, String filename) {
    }

    private ProjectReceipts() {
    }

    public static List<Receipt> of(List<Incomse> incomes, List<Expense> expenses, List<Transfer> transfers,
                                   String partnerId) {
        List<Receipt> receipts = new ArrayList<>();
        for (Incomse i : incomes) {
            add(receipts, partnerId, i.getImage(), i.getCancelled(), i.getPartnerId(),
                    new Receipt(i.getCreatedAt(), "income", i.getDescription(), i.getAmount(), i.getCurrency(),
                            i.getPartnerId(), null));
        }
        for (Expense e : expenses) {
            add(receipts, partnerId, e.getImage(), e.getCancelled(), e.getPartnerId(),
                    new Receipt(e.getCreatedAt(), "expense", e.getDescription(), e.getAmount(), e.getCurrency(),
                            e.getPartnerId(), null));
        }
        for (Transfer t : transfers) {
            add(receipts, partnerId, t.getImage(), t.getCancelled(), t.getPartnerId(),
                    new Receipt(t.getCreatedAt(), "transfer", t.getDescription(), t.getAmountSent(),
                            t.getSourceCurrency(), t.getPartnerId(), null));
        }
        receipts.sort(Comparator.comparing(Receipt::date, Comparator.nullsLast(Comparator.naturalOrder())));
        return receipts;
    }

    private static void add(List<Receipt> receipts, String partnerId, Map<String, String> image, Boolean cancelled,
                            String rowPartner, Receipt row) {
        String file = ImageFiles.filenameOf(image);
        if (file == null || Cancellation.isCancelled(cancelled)) return;
        if (partnerId != null && !partnerId.equals(rowPartner)) return;
        receipts.add(new Receipt(row.date(), row.kind(), row.description(), row.amount(), row.currency(),
                row.partnerId(), file));
    }
}