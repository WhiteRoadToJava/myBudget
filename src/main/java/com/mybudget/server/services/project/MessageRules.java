package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.MessageRequest;

import java.time.LocalDate;
import java.util.Locale;

// The rules of a project message, without the database (so they can be tested alone).
// Throws IllegalArgumentException (400).
public final class MessageRules {
    public static final int MAX_TEXT = 1000;
    // a worker writes at most this many messages a day to one project
    public static final int DAILY_LIMIT = 30;

    // a checked message: what the service saves
    public record Checked(String text, String kind, String aboutType, LocalDate aboutDate, String aboutPaymentId) {
    }

    private MessageRules() {
    }

    // fromWorker: only a worker objects; the owner writes plain messages
    public static Checked check(MessageRequest request, boolean fromWorker, LocalDate today) {
        String text = text(request.getText());
        String kind = request.getKind() == null || request.getKind().isBlank()
                ? "MESSAGE" : request.getKind().trim().toUpperCase(Locale.ROOT);
        if (!"MESSAGE".equals(kind) && !"OBJECTION".equals(kind)) throw new IllegalArgumentException("Unknown kind");
        if ("MESSAGE".equals(kind)) return new Checked(text, kind, null, null, null);
        if (!fromWorker) throw new IllegalArgumentException("Only the worker objects");
        String about = request.getAboutType() == null ? "" : request.getAboutType().trim().toUpperCase(Locale.ROOT);
        switch (about) {
            case "DAY" -> {
                if (request.getAboutDate() == null) throw new IllegalArgumentException("Which day?");
                if (request.getAboutDate().isAfter(today)) throw new IllegalArgumentException("The day is in the future");
                return new Checked(text, kind, about, request.getAboutDate(), null);
            }
            case "PAYMENT" -> {
                if (request.getAboutPaymentId() == null || request.getAboutPaymentId().isBlank()) {
                    throw new IllegalArgumentException("Which payment?");
                }
                return new Checked(text, kind, about, null, request.getAboutPaymentId().trim());
            }
            default -> throw new IllegalArgumentException("An objection is about a day or a payment");
        }
    }

    public static String text(String value) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) throw new IllegalArgumentException("The message is empty");
        if (v.length() > MAX_TEXT) throw new IllegalArgumentException("The message is too long");
        return v;
    }
}