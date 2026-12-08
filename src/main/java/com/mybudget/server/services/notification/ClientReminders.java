package com.mybudget.server.services.notification;

import com.mybudget.server.dto.project.ClientAmount;
import com.mybudget.server.modules.enums.NotificationType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

// When to tell the user about a project client's due date. Pure, no database.
public final class ClientReminders {

    private ClientReminders() {
    }

    // the day before: "pays tomorrow"; the day after: "did not pay on time"; else nothing
    public static Optional<NotificationType> typeFor(LocalDate dueDate, LocalDate today) {
        if (dueDate == null || today == null) return Optional.empty();
        if (dueDate.equals(today.plusDays(1))) return Optional.of(NotificationType.CLIENT_PAYMENT_DUE);
        if (dueDate.equals(today.minusDays(1))) return Optional.of(NotificationType.CLIENT_PAYMENT_LATE);
        return Optional.empty();
    }

    // what he still owes, per currency: "1200 USD + 300.5 SEK"; empty = nothing owed (no reminder)
    public static String owed(List<ClientAmount> amounts) {
        if (amounts == null) return "";
        return amounts.stream()
                .filter(a -> a.due() > 0.004)
                .map(a -> BigDecimal.valueOf(a.due()).stripTrailingZeros().toPlainString() + " " + a.currency())
                .collect(Collectors.joining(" + "));
    }
}
