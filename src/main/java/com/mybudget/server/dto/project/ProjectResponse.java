package com.mybudget.server.dto.project;

import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectWorker;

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
        List<PartnerBalance> partners,
        // the project's clients: what each bought, paid and still owes (per currency)
        List<ClientBalance> clients,
        // what the project sells
        List<ProjectItem> items,
        // sales, paid, owed and the profit counting what is owed (per currency); empty = no sales
        List<SalesTotal> sales,
        long saleLines,
        // each item: bought, sold, left, average cost, profit, value of the stock left
        List<ItemStock> stock,
        List<ProjectWorker> workers,
        // each worker: due, paid, balance (in his currency), his months
        List<WorkerBalance> workerBalances
) {
}