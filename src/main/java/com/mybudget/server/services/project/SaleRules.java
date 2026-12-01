package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SaleRequest;
import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectSale;

import java.time.LocalDate;

// Turns a sale request into a sale line; throws IllegalArgumentException (400).
// item = the project's item when the request names one (its currency and price are the defaults).
// The client and the currency are checked by the service.
public final class SaleRules {

    public static final int DESCRIPTION_MAX = 200;
    public static final int NOTE_MAX = 500;
    public static final double MAX_AMOUNT = 1_000_000_000_000d;

    private SaleRules() {
    }

    public static void fill(ProjectSale sale, SaleRequest request, ProjectItem item, LocalDate today) {
        if (request.getClientId() == null || request.getClientId().isBlank()) {
            throw new IllegalArgumentException("A sale needs a client");
        }
        String description = trimmed(request.getDescription());
        if (description != null && description.length() > DESCRIPTION_MAX) {
            throw new IllegalArgumentException("The description is too long");
        }
        if (item == null && description == null) {
            throw new IllegalArgumentException("A quick sale needs a description");
        }
        double quantity = request.getQuantity() == null ? 1 : request.getQuantity();
        if (Double.isNaN(quantity) || Double.isInfinite(quantity) || quantity <= 0) {
            throw new IllegalArgumentException("The quantity is above zero");
        }
        Double price = request.getUnitPrice() != null ? request.getUnitPrice() : item == null ? null : item.getPrice();
        if (price == null || price.isNaN() || price.isInfinite() || price < 0) {
            throw new IllegalArgumentException("The price is zero or more");
        }
        double amount = round(quantity * price);
        if (amount <= 0) throw new IllegalArgumentException("The amount is above zero");
        if (amount > MAX_AMOUNT) throw new IllegalArgumentException("The amount is too big");
        String currency = trimmed(request.getCurrency());
        if (currency == null && item != null) currency = item.getCurrency();
        if (currency == null) throw new IllegalArgumentException("A sale needs a currency");
        LocalDate date = request.getDate() == null ? today : request.getDate();
        if (date.isAfter(today)) throw new IllegalArgumentException("The date is in the future");
        String note = trimmed(request.getNote());
        if (note != null && note.length() > NOTE_MAX) throw new IllegalArgumentException("The note is too long");

        sale.setClientId(request.getClientId().trim());
        sale.setItemId(item == null ? null : item.getId());
        sale.setDescription(description);
        sale.setQuantity(quantity);
        sale.setUnitPrice(price);
        sale.setAmount(amount);
        sale.setCurrency(currency);
        sale.setDate(date);
        sale.setNote(note);
    }

    private static String trimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}