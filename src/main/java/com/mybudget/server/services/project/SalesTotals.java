package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.dto.project.SalesTotal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// A project's sales per currency, and the profit counting what the clients still owe:
// salesProfit = sales - money out. Nothing when the project has no sale lines.
// Payments from clients of a currency are counted even if it has no sales (paid ahead).
public final class SalesTotals {

    private SalesTotals() {
    }

    public static List<SalesTotal> of(List<ClientBalances.Sold> sold, List<ClientBalances.Paid> paid,
                                      List<ProjectTotal> totals) {
        List<SalesTotal> result = new ArrayList<>();
        if (sold.isEmpty()) return result;
        Map<String, double[]> byCurrency = new LinkedHashMap<>(); // [sales, paid, moneyOut]
        for (ClientBalances.Sold s : sold) {
            if (s.currency() == null) continue;
            byCurrency.computeIfAbsent(s.currency(), c -> new double[3])[0] += s.amount();
        }
        for (ClientBalances.Paid p : paid) {
            if (p.cancelled() || p.currency() == null) continue;
            byCurrency.computeIfAbsent(p.currency(), c -> new double[3])[1] += p.amount();
        }
        for (ProjectTotal t : totals) {
            if (t.moneyOut() == 0) continue;
            byCurrency.computeIfAbsent(t.currency(), c -> new double[3])[2] += t.moneyOut();
        }
        byCurrency.forEach((currency, sums) -> result.add(new SalesTotal(currency,
                ClientBalances.round(sums[0]), ClientBalances.round(sums[1]),
                ClientBalances.round(sums[0] - sums[1]), ClientBalances.round(sums[0] - sums[2]))));
        return result;
    }
}