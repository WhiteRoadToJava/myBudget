package com.mybudget.server.services.currency;

import com.mybudget.server.dto.currency.CurrencyResponse;
import com.mybudget.server.dto.currency.UpdateCurrencyRequest;
import com.mybudget.server.exeptions.ConflictException;
import com.mybudget.server.modules.SupportedCurrency;
import com.mybudget.server.repositories.SupportedCurrencyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurrencyCatalogTest {

    // a small in-memory "database" behind the mocked repository
    private final Map<String, SupportedCurrency> rows = new LinkedHashMap<>();
    private CurrencyCatalog catalog;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        SupportedCurrencyRepository repository = mock(SupportedCurrencyRepository.class);
        when(repository.count()).thenAnswer(i -> (long) rows.size());
        when(repository.findAll()).thenAnswer(i -> new ArrayList<>(rows.values()));
        when(repository.findAllByOrderByPositionAsc()).thenAnswer(i -> rows.values().stream()
                .sorted(Comparator.comparingInt(SupportedCurrency::getPosition)).toList());
        when(repository.findById(anyString())).thenAnswer(i -> Optional.ofNullable(rows.get((String) i.getArgument(0))));
        when(repository.existsById(anyString())).thenAnswer(i -> rows.containsKey((String) i.getArgument(0)));
        when(repository.save(any())).thenAnswer(i -> {
            SupportedCurrency c = i.getArgument(0);
            rows.put(c.getCode(), c);
            return c;
        });
        when(repository.saveAll(anyList())).thenAnswer(i -> {
            ((List<SupportedCurrency>) i.getArgument(0)).forEach(c -> rows.put(c.getCode(), c));
            return i.getArgument(0);
        });
        catalog = new CurrencyCatalog(repository);
        catalog.fillAtFirstStart();
    }

    @Test
    void theFirstStartKeepsTodaysCurrencies() {
        assertEquals(List.of("SEK", "EUR", "USD", "GBP", "AED", "SAR", "TRY", "JPY", "SYP"),
                catalog.all().stream().map(CurrencyResponse::code).toList());
        assertEquals("SEK", catalog.requireEnabled(" sek "));
        assertEquals("SYP", catalog.requirePayment("syp"));
        // SYP is for payments only, GBP for accounts only
        assertThrows(IllegalArgumentException.class, () -> catalog.requireEnabled("SYP"));
        assertThrows(IllegalArgumentException.class, () -> catalog.requirePayment("GBP"));
    }

    @Test
    void aSecondStartChangesNothing() {
        catalog.update("SEK", disable());
        catalog.fillAtFirstStart();
        assertFalse(catalog.all().get(0).enabled());
    }

    @Test
    void anAddedCurrencyComesLastAndCanBeUsed() {
        CurrencyResponse added = catalog.add("nok");
        assertEquals("NOK", added.code());
        assertEquals(9, added.position());
        assertEquals("NOK", catalog.requireEnabled("NOK"));
        assertThrows(ConflictException.class, () -> catalog.add("NOK"));
        assertThrows(IllegalArgumentException.class, () -> catalog.add("XYZ"));
    }

    @Test
    void aDisabledCurrencyIsRefusedButStaysInTheList() {
        catalog.update("JPY", disable());
        assertThrows(IllegalArgumentException.class, () -> catalog.requireEnabled("JPY"));
        assertTrue(catalog.all().stream().anyMatch(c -> c.code().equals("JPY")));
        assertFalse(catalog.usable().stream().anyMatch(c -> c.code().equals("JPY")));
        // still listed for users while it is a payment currency
        assertTrue(catalog.usable().stream().anyMatch(c -> c.code().equals("SYP")));
    }

    @Test
    void theLastCurrencyForAccountsCanNotBeSwitchedOff() {
        for (String code : List.of("SEK", "EUR", "USD", "GBP", "AED", "SAR", "TRY")) {
            catalog.update(code, disable());
        }
        assertThrows(IllegalArgumentException.class, () -> catalog.update("JPY", disable()));
    }

    @Test
    void theAdminOrdersTheList() {
        List<String> codes = new ArrayList<>(catalog.all().stream().map(CurrencyResponse::code).toList());
        codes.add(0, codes.remove(codes.size() - 1));
        assertEquals(codes, catalog.order(codes).stream().map(CurrencyResponse::code).toList());
    }

    private UpdateCurrencyRequest disable() {
        UpdateCurrencyRequest request = new UpdateCurrencyRequest();
        request.setEnabled(false);
        return request;
    }
}