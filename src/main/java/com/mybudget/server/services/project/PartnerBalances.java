package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerAmount;
import com.mybudget.server.dto.project.PartnerBalance;
import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.modules.project.ProjectPartner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// What each partner put in, his part of the profit, what he got, and what is still due to him,
// per currency. The profit is the project's cash profit (ProjectTotals) in that currency.
public final class PartnerBalances {

    // one movement of a partner: capital = he put it in, else he received it
    public record PartnerFlow(String partnerId, String currency, double amount, boolean capital) {
    }

    private PartnerBalances() {
    }

    public static List<PartnerBalance> of(List<ProjectPartner> partners, List<ProjectTotal> totals, List<PartnerFlow> flows) {
        List<PartnerBalance> result = new ArrayList<>();
        if (partners == null) return result;
        for (ProjectPartner partner : partners) {
            double share = partner.getShare() == null ? 0 : partner.getShare();
            Map<String, double[]> byCurrency = new LinkedHashMap<>(); // [capital, received]
            for (PartnerFlow flow : flows) {
                if (!partner.getId().equals(flow.partnerId()) || flow.currency() == null || flow.amount() == 0) continue;
                double[] sums = byCurrency.computeIfAbsent(flow.currency(), c -> new double[2]);
                sums[flow.capital() ? 0 : 1] += flow.amount();
            }
            Set<String> currencies = new LinkedHashSet<>();
            totals.forEach(t -> currencies.add(t.currency()));
            currencies.addAll(byCurrency.keySet());
            List<PartnerAmount> amounts = new ArrayList<>();
            for (String currency : currencies) {
                double profit = totals.stream().filter(t -> t.currency().equals(currency))
                        .mapToDouble(ProjectTotal::profit).sum();
                double[] sums = byCurrency.getOrDefault(currency, new double[2]);
                double profitShare = round(profit * share / 100.0);
                amounts.add(new PartnerAmount(currency, round(sums[0]), profitShare, round(sums[1]),
                        round(sums[0] + profitShare - sums[1])));
            }
            result.add(new PartnerBalance(partner.getId(), partner.getName(), partner.getAccountId(), share, amounts));
        }
        return result;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}