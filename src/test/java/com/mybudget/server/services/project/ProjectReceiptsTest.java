package com.mybudget.server.services.project;

import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProjectReceiptsTest {

    private static final LocalDateTime D1 = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime D2 = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final LocalDateTime D3 = LocalDateTime.of(2026, 12, 3, 10, 0);

    private static Map<String, String> photo(String name) {
        return Map.of("filename", name, "url", "/api/user/images/" + name);
    }

    private static Expense expense(LocalDateTime at, String partner, Map<String, String> image, Boolean cancelled) {
        Expense e = new Expense();
        e.setCreatedAt(at);
        e.setAmount(150);
        e.setCurrency("SEK");
        e.setDescription("Tyres");
        e.setPartnerId(partner);
        e.setImage(image);
        e.setCancelled(cancelled);
        return e;
    }

    private static Incomse income(LocalDateTime at, String partner, Map<String, String> image) {
        Incomse i = new Incomse();
        i.setCreatedAt(at);
        i.setAmount(32500);
        i.setCurrency("SEK");
        i.setPartnerId(partner);
        i.setImage(image);
        return i;
    }

    private static Transfer transfer(LocalDateTime at, String partner, Map<String, String> image) {
        Transfer t = new Transfer();
        t.setCreatedAt(at);
        t.setAmountSent(500.0);
        t.setSourceCurrency("USD");
        t.setPartnerId(partner);
        t.setImage(image);
        return t;
    }

    @Test
    void takesTheRowsWithAPhotoOldestFirst() {
        List<ProjectReceipts.Receipt> receipts = ProjectReceipts.of(
                List.of(income(D3, "a", photo("u_i.jpg")), income(D1, null, Map.of("filename", "", "url", ""))),
                List.of(expense(D2, "b", photo("u_e.jpg"), null)),
                List.of(transfer(D1, null, photo("u_t.png"))),
                null);
        assertEquals(List.of("u_t.png", "u_e.jpg", "u_i.jpg"), receipts.stream().map(ProjectReceipts.Receipt::filename).toList());
        assertEquals("transfer", receipts.get(0).kind());
        assertEquals(500, receipts.get(0).amount());
        assertEquals("USD", receipts.get(0).currency());
    }

    @Test
    void leavesOutCancelledRows() {
        assertEquals(List.of(), ProjectReceipts.of(List.of(),
                List.of(expense(D1, null, photo("u_e.jpg"), true)), List.of(), null));
    }

    @Test
    void givesAPartnerOnlyHisRows() {
        List<ProjectReceipts.Receipt> receipts = ProjectReceipts.of(
                List.of(income(D1, "a", photo("u_i.jpg"))),
                List.of(expense(D2, "b", photo("u_e.jpg"), false)),
                List.of(transfer(D3, null, photo("u_t.png"))),
                "b");
        assertEquals(1, receipts.size());
        assertEquals("u_e.jpg", receipts.get(0).filename());
        assertEquals("b", receipts.get(0).partnerId());
    }
}