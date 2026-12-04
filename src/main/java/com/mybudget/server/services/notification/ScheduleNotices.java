package com.mybudget.server.services.notification;

import com.mybudget.server.modules.Schedule;
import com.mybudget.server.modules.enums.TransactionType;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

// The values a schedule's notification carries: its name, what it does, how much and in which currency
public final class ScheduleNotices {

    private ScheduleNotices() {
    }

    public static Map<String, String> params(Schedule s) {
        Map<String, String> params = new HashMap<>();
        params.put("name", s.getName() == null ? "" : s.getName());
        TransactionType kind = s.getTransactionTypes() == null || s.getTransactionTypes().isEmpty()
                ? null : s.getTransactionTypes().iterator().next();
        if (kind != null) params.put("kind", kind.name());
        BigDecimal amount = s.getAmountSend();
        if (amount != null) params.put("amount", amount.stripTrailingZeros().toPlainString());
        if (s.getSourceCurrency() != null) params.put("currency", s.getSourceCurrency());
        return params;
    }
}