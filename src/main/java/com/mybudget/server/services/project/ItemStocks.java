package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ItemStock;
import com.mybudget.server.modules.project.ProjectItem;

import java.util.ArrayList;
import java.util.List;

// Stock and profit of each item, with the average cost of all its purchases (not FIFO).
public final class ItemStocks {

    // an expense that bought units of an item: cost in the item's currency, paid = what left the
    // account (in paidCurrency); a cancelled purchase counts for nothing
    public record Bought(String itemId, double quantity, double cost, String paidCurrency, double paid,
                         boolean cancelled) {
    }

    // a sale line of an item
    public record SoldUnits(String itemId, double quantity, String currency, double amount) {
    }

    private ItemStocks() {
    }

    public static List<ItemStock> of(List<ProjectItem> items, List<Bought> bought, List<SoldUnits> sold) {
        List<ItemStock> result = new ArrayList<>();
        if (items == null) return result;
        for (ProjectItem item : items) {
            double boughtUnits = 0, cost = 0, soldUnits = 0, sales = 0;
            for (Bought b : bought) {
                if (b.cancelled() || !item.getId().equals(b.itemId())) continue;
                boughtUnits += b.quantity();
                cost += b.cost();
            }
            for (SoldUnits s : sold) {
                if (!item.getId().equals(s.itemId())) continue;
                soldUnits += s.quantity();
                // a sale in another currency than the item's cannot be compared with its cost
                if (item.getCurrency() != null && item.getCurrency().equals(s.currency())) sales += s.amount();
            }
            double average = boughtUnits > 0 ? cost / boughtUnits : 0;
            double left = boughtUnits - soldUnits;
            double costOfSold = average * soldUnits;
            result.add(new ItemStock(item.getId(), item.getName(), item.getCurrency(), item.isTrackStock(),
                    round(boughtUnits), round(soldUnits), round(left), round(average), round(costOfSold),
                    round(sales), round(sales - costOfSold), round(Math.max(left, 0) * average)));
        }
        return result;
    }

    static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
