package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SettlementRequest;
import com.mybudget.server.modules.project.ProjectSettlement;

import java.time.LocalDate;
import java.util.Set;

// Turns a settlement request into a settlement; throws IllegalArgumentException (400).
// partnerIds: the project's partners. The currency and the transfer are checked by the service.
public final class SettlementRules {

    public static final int NOTE_MAX = 500;
    public static final double MAX_AMOUNT = 1_000_000_000_000d;

    private SettlementRules() {
    }

    public static void fill(ProjectSettlement settlement, SettlementRequest request, Set<String> partnerIds, LocalDate today) {
        String from = trimmed(request.getFromPartnerId());
        String to = trimmed(request.getToPartnerId());
        if (from == null || to == null) throw new IllegalArgumentException("A settlement needs two partners");
        if (!partnerIds.contains(from) || !partnerIds.contains(to)) throw new IllegalArgumentException("Unknown partner");
        if (from.equals(to)) throw new IllegalArgumentException("A partner cannot pay himself");
        Double amount = request.getAmount();
        if (amount == null || amount.isNaN() || amount.isInfinite() || amount <= 0) {
            throw new IllegalArgumentException("The amount is above zero");
        }
        double rounded = Math.round(amount * 100.0) / 100.0;
        if (rounded <= 0) throw new IllegalArgumentException("The amount is above zero");
        if (rounded > MAX_AMOUNT) throw new IllegalArgumentException("The amount is too big");
        String currency = trimmed(request.getCurrency());
        if (currency == null) throw new IllegalArgumentException("A settlement needs a currency");
        LocalDate date = request.getDate() == null ? today : request.getDate();
        if (date.isAfter(today)) throw new IllegalArgumentException("The date is in the future");
        String note = trimmed(request.getNote());
        if (note != null && note.length() > NOTE_MAX) throw new IllegalArgumentException("The note is too long");

        settlement.setFromPartnerId(from);
        settlement.setToPartnerId(to);
        settlement.setAmount(rounded);
        settlement.setCurrency(currency.toUpperCase());
        settlement.setDate(date);
        settlement.setNote(note);
        settlement.setTransferId(trimmed(request.getTransferId()));
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
