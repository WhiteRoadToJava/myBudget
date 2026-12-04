package com.mybudget.server.services.project;

import com.mybudget.server.modules.enums.ProjectKind;

import java.time.LocalDate;
import java.util.Locale;

// Checks of what the user types for a project; throws IllegalArgumentException (400)
public final class ProjectRules {

    public static final int NAME_MAX = 100;
    public static final int NOTES_MAX = 1000;

    private ProjectRules() {
    }

    public static String name(String value) {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty()) throw new IllegalArgumentException("A project needs a name");
        if (name.length() > NAME_MAX) throw new IllegalArgumentException("The name is too long");
        return name;
    }

    public static ProjectKind kind(String value) {
        if (value == null || value.isBlank()) return ProjectKind.MIXED;
        try {
            return ProjectKind.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown project kind: " + value);
        }
    }

    public static String notes(String value) {
        if (value == null || value.isBlank()) return null;
        String notes = value.trim();
        if (notes.length() > NOTES_MAX) throw new IllegalArgumentException("The notes are too long");
        return notes;
    }

    public static void dates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) {
            throw new IllegalArgumentException("The end date is before the start date");
        }
    }

    // null when there is no budget; a budget needs a currency and is not negative
    public static Double budget(Double budget, String currency) {
        if (budget == null || budget == 0) return null;
        if (budget < 0 || budget.isNaN() || budget.isInfinite()) {
            throw new IllegalArgumentException("The budget must be a positive amount");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("A budget needs a currency");
        }
        return budget;
    }
}