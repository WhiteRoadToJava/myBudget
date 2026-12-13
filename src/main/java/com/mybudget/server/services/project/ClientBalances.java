package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientAmount;
import com.mybudget.server.dto.project.ClientBalance;
import com.mybudget.server.modules.project.ProjectClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// What each client bought, paid and still owes, per currency.
// A payment counts in the currency it settles (settledCurrency), not the one it came in.
public final class ClientBalances {

    // a sale line: what the client owes
    public record Sold(String clientId, String currency, double amount) {
    }

    // a payment (an income linked to the client); a cancelled one counts for nothing
    public record Paid(String clientId, String currency, double amount, boolean cancelled) {
    }

    private ClientBalances() {
    }

    public static List<ClientBalance> of(List<ProjectClient> clients, List<Sold> sold, List<Paid> paid) {
        List<ClientBalance> result = new ArrayList<>();
        if (clients == null) return result;
        for (ProjectClient client : clients) {
            Map<String, double[]> byCurrency = new LinkedHashMap<>(); // [sold, paid]
            for (Sold s : sold) {
                if (!client.getId().equals(s.clientId()) || s.currency() == null) continue;
                byCurrency.computeIfAbsent(s.currency(), c -> new double[2])[0] += s.amount();
            }
            for (Paid p : paid) {
                if (p.cancelled() || !client.getId().equals(p.clientId()) || p.currency() == null) continue;
                byCurrency.computeIfAbsent(p.currency(), c -> new double[2])[1] += p.amount();
            }
            List<ClientAmount> amounts = new ArrayList<>();
            byCurrency.forEach((currency, sums) ->
                    amounts.add(new ClientAmount(currency, round(sums[0]), round(sums[1]), round(sums[0] - sums[1]))));
            result.add(new ClientBalance(client.getId(), client.getName(), client.getPhone(), client.getNotes(), amounts,
                    client.getDueDate(), client.getRemindedAt()));
        }
        return result;
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}