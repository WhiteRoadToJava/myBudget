package com.mybudget.server.dto.project;

import java.time.LocalDate;

public record SettlementResponse(String id, String fromPartnerId, String toPartnerId, double amount,
                                 String currency, LocalDate date, String note, String transferId) {
}
