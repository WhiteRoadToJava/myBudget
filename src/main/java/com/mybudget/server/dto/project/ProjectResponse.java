package com.mybudget.server.dto.project;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(
        String id,
        String name,
        String kind,
        String status,
        LocalDate startDate,
        LocalDate endDate,
        String notes,
        Double budget,
        String budgetCurrency,
        LocalDateTime createdAt,
        LocalDateTime closedAt,
        // one line per currency, most money first
        List<ProjectTotal> totals,
        // rows linked to the project, cancelled ones included
        long transactions,
        // each partner: share, capital, part of the profit, received, due (per currency)
        List<PartnerBalance> partners

) {
}