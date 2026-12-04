package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ItemStock;
import com.mybudget.server.modules.project.ProjectItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemStocksTest {

    private final ProjectItem oil = new ProjectItem("oil", "Oil can", "OTHER", "can", "SEK", 150.0, true);

    // 40 cans for 4,000 and 10 more for 1,500 → average 110; 30 sold for 150 each
    @Test
    void averageCostStockAndProfit() {
        ItemStock s = ItemStocks.of(List.of(oil),
                List.of(new ItemStocks.Bought("oil", 40, 4000, "SEK", 4000, false),
                        new ItemStocks.Bought("oil", 10, 1500, "SEK", 1500, false),
                        new ItemStocks.Bought("oil", 99, 9999, "SEK", 9999, true)),
                List.of(new ItemStocks.SoldUnits("oil", 30, "SEK", 4500))).get(0);
        assertEquals(50, s.bought());
        assertEquals(30, s.sold());
        assertEquals(20, s.left());
        assertEquals(110, s.averageCost());
        assertEquals(3300, s.costOfSold());
        assertEquals(4500, s.sales());
        assertEquals(1200, s.profit());
        assertEquals(2200, s.stockValue());
    }

    @Test
    void sellingMoreThanBoughtLeavesNoStockValue() {
        ItemStock s = ItemStocks.of(List.of(oil), List.of(new ItemStocks.Bought("oil", 2, 200, "SEK", 200, false)),
                List.of(new ItemStocks.SoldUnits("oil", 3, "SEK", 450))).get(0);
        assertEquals(-1, s.left());
        assertEquals(0, s.stockValue());
        assertEquals(300, s.costOfSold());
    }
}
