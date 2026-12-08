package com.mybudget.server.dto.importing;

import java.time.LocalDateTime;

// one row of the file, after the user chose the account and category for it.
// type: "incomse" or "expense"; amount: positive; category: the user's category key or null
public record ImportRow(
        String type,
        String accountId,
        String currency,
        Double amount,
        String category,
        String description,
        LocalDateTime date
) {
}
