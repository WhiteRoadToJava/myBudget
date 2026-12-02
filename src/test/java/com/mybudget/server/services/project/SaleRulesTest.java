package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SaleRequest;
import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectSale;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SaleRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);
    private final ProjectItem hour = new ProjectItem("i1", "Digging", "HOUR", null, "SEK", 450.0, false);

    private SaleRequest request() {
        SaleRequest r = new SaleRequest();
        r.setClientId("c1");
        return r;
    }

    @Test
    void anItemGivesThePriceAndCurrency() {
        SaleRequest r = request();
        r.setQuantity(3.5);
        ProjectSale sale = new ProjectSale();
        SaleRules.fill(sale, r, hour, TODAY);
        assertEquals("i1", sale.getItemId());
        assertEquals(450, sale.getUnitPrice());
        assertEquals(1575, sale.getAmount());
        assertEquals("SEK", sale.getCurrency());
        assertEquals(TODAY, sale.getDate());
    }

    @Test
    void aQuickSaleNeedsADescriptionAndCurrency() {
        SaleRequest r = request();
        r.setUnitPrice(200.0);
        r.setCurrency("SEK");
        assertThrows(IllegalArgumentException.class, () -> SaleRules.fill(new ProjectSale(), r, null, TODAY));
        r.setDescription("  Moving soil ");
        ProjectSale sale = new ProjectSale();
        SaleRules.fill(sale, r, null, TODAY);
        assertNull(sale.getItemId());
        assertEquals("Moving soil", sale.getDescription());
        assertEquals(1, sale.getQuantity());
        assertEquals(200, sale.getAmount());
    }

    @Test
    void wrongValuesAreRefused() {
        SaleRequest noClient = new SaleRequest();
        assertThrows(IllegalArgumentException.class, () -> SaleRules.fill(new ProjectSale(), noClient, hour, TODAY));
        SaleRequest zero = request();
        zero.setQuantity(0.0);
        assertThrows(IllegalArgumentException.class, () -> SaleRules.fill(new ProjectSale(), zero, hour, TODAY));
        SaleRequest future = request();
        future.setDate(TODAY.plusDays(1));
        assertThrows(IllegalArgumentException.class, () -> SaleRules.fill(new ProjectSale(), future, hour, TODAY));
    }
}
