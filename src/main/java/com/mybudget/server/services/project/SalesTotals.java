package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ItemStock;
import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.dto.project.SalesTotal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// A project's sales per currency, and its profit:
// salesProfit = sales - money out (counting what the clients still owe);
// profit = sales - cost of the units sold - running costs, so stock still on hand is no loss
// (running costs = money out that did not buy stock). Nothing without sale lines or purchases.
// Payments from clients of a currency are counted even if it has no sales (paid ahead).
public final class SalesTotals {

    private SalesTotals() {
    }

    public static List<SalesTotal> of(List<ClientBalances.Sold> sold, List<ClientBalances.Paid> paid,
                                      List<ProjectTotal> totals) {
        return of(sold, paid, totals, List.of(), List.of());
    }

    public static List<SalesTotal> of(List<ClientBalances.Sold> sold, List<ClientBalances.Paid> paid,
                                      List<ProjectTotal> totals, List<ItemStock> stocks,
                                      List<ItemStocks.Bought> bought) {
        List<SalesTotal> result = new ArrayList<>();
        boolean purchases = bought.stream().anyMatch(b -> !b.cancelled());
        if (sold.isEmpty() && !purchases) return result;
        // [sales, paid, moneyOut, costOfSold, stockPaid]
        Map<String, double[]> byCurrency = new LinkedHashMap<>();
        for (ClientBalances.Sold s : sold) {
            if (s.currency() == null) continue;
            byCurrency.computeIfAbsent(s.currency(), c -> new double[5])[0] += s.amount();
        }
        for (ClientBalances.Paid p : paid) {
            if (p.cancelled() || p.currency() == null) continue;
            byCurrency.computeIfAbsent(p.currency(), c -> new double[5])[1] += p.amount();
        }
        for (ProjectTotal t : totals) {
            if (t.moneyOut() == 0) continue;
            byCurrency.computeIfAbsent(t.currency(), c -> new double[5])[2] += t.moneyOut();
        }
        for (ItemStock s : stocks) {
            if (s.costOfSold() == 0 || s.currency() == null) continue;
            byCurrency.computeIfAbsent(s.currency(), c -> new double[5])[3] += s.costOfSold();
        }
        for (ItemStocks.Bought b : bought) {
            if (b.cancelled() || b.paidCurrency() == null) continue;
            byCurrency.computeIfAbsent(b.paidCurrency(), c -> new double[5])[4] += b.paid();
        }
        byCurrency.forEach((currency, x) -> {
            double running = x[2] - x[4];
            result.add(new SalesTotal(currency, r(x[0]), r(x[1]), r(x[0] - x[1]), r(x[0] - x[2]),
                    r(x[3]), r(running), r(x[0] - x[3] - running)));
        });
        return result;
    }

    private static double r(double value) {
        return ClientBalances.round(value);
    }
}
