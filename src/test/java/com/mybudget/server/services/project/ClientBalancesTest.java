package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientAmount;
import com.mybudget.server.dto.project.ClientBalance;
import com.mybudget.server.modules.project.ProjectClient;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientBalancesTest {

    private final List<ProjectClient> clients = List.of(
            new ProjectClient("c1", "Ali", null, null),
            new ProjectClient("c2", "Sami", "0700", null));

    @Test
    void soldMinusPaidPerCurrency() {
        List<ClientBalance> result = ClientBalances.of(clients,
                List.of(new ClientBalances.Sold("c1", "SEK", 500), new ClientBalances.Sold("c1", "SEK", 250),
                        new ClientBalances.Sold("c1", "USD", 40)),
                List.of(new ClientBalances.Paid("c1", "SEK", 300, false)));
        ClientBalance ali = result.get(0);
        assertEquals(2, ali.amounts().size());
        ClientAmount sek = ali.amounts().get(0);
        assertEquals("SEK", sek.currency());
        assertEquals(750, sek.sold());
        assertEquals(300, sek.paid());
        assertEquals(450, sek.due());
        assertEquals(40, ali.amounts().get(1).due());
    }

    @Test
    void aCancelledPaymentCountsForNothing() {
        List<ClientBalance> result = ClientBalances.of(clients,
                List.of(new ClientBalances.Sold("c1", "SEK", 100)),
                List.of(new ClientBalances.Paid("c1", "SEK", 100, true)));
        assertEquals(100, result.get(0).amounts().get(0).due());
    }

    @Test
    void payingAheadLeavesADueBelowZero() {
        List<ClientBalance> result = ClientBalances.of(clients, List.of(),
                List.of(new ClientBalances.Paid("c2", "SEK", 80, false)));
        assertTrue(result.get(0).amounts().isEmpty());
        assertEquals(-80, result.get(1).amounts().get(0).due());
        assertEquals("0700", result.get(1).phone());
    }
}
