package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ProjectTotal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Adds up a project's money per currency. A cancelled row and its reversal cancel out,
// so over the whole project a cancelled row counts as nothing.
public final class ProjectTotals {

    // one movement of money: amount > 0 comes in, amount < 0 goes out
    public record Flow(String currency, double amount, boolean cancelled) {
    }

    private ProjectTotals() {
    }

    public static List<ProjectTotal> of(List<Flow> flows) {
        Map<String, double[]> byCurrency = new LinkedHashMap<>();
        for (Flow flow : flows) {
            if (flow == null || flow.cancelled() || flow.amount() == 0 || flow.currency() == null) continue;
            double[] sums = byCurrency.computeIfAbsent(flow.currency(), c -> new double[2]);
            if (flow.amount() > 0) sums[0] += flow.amount();
            else sums[1] += -flow.amount();
        }
        List<ProjectTotal> totals = new ArrayList<>();
        byCurrency.forEach((currency, sums) ->
                totals.add(new ProjectTotal(currency, round(sums[0]), round(sums[1]), round(sums[0] - sums[1]))));
        // the currency with the most money first, then by code
        totals.sort(Comparator.comparingDouble((ProjectTotal t) -> -(t.moneyIn() + t.moneyOut()))
                .thenComparing(ProjectTotal::currency));
        return totals;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}