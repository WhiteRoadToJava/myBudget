package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerAmount;
import com.mybudget.server.dto.project.PartnerBalance;
import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.modules.project.ProjectPartner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// The car project of 8 Dec 2026: Abbas took the whole sale, then pays Altaha his part.
class PartnerSettlementBalancesTest {

    private static ProjectPartner partner(String id, String name) {
        ProjectPartner p = new ProjectPartner();
        p.setId(id);
        p.setName(name);
        p.setShare(50.0);
        return p;
    }

    private static PartnerAmount sek(List<PartnerBalance> balances, String id) {
        return balances.stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow()
                .amounts().stream().filter(a -> a.currency().equals("SEK")).findFirst().orElseThrow();
    }

    @Test
    void aSettlementMovesWhatWasReceivedFromThePayerToTheReceiver() {
        List<ProjectPartner> partners = List.of(partner("a", "Abbas"), partner("b", "Altaha"));
        List<ProjectTotal> totals = List.of(new ProjectTotal("SEK", 32500, 28650, 3850));
        List<PartnerBalances.PartnerFlow> before = List.of(
                new PartnerBalances.PartnerFlow("a", "SEK", 17000, true),
                new PartnerBalances.PartnerFlow("b", "SEK", 11650, true),
                new PartnerBalances.PartnerFlow("a", "SEK", 32500, false));
        assertEquals(-13575, sek(PartnerBalances.of(partners, totals, before), "a").due());
        assertEquals(13575, sek(PartnerBalances.of(partners, totals, before), "b").due());

        List<PartnerBalances.PartnerFlow> after = new java.util.ArrayList<>(before);
        after.add(new PartnerBalances.PartnerFlow("a", "SEK", -13575, false));
        after.add(new PartnerBalances.PartnerFlow("b", "SEK", 13575, false));
        List<PartnerBalance> settled = PartnerBalances.of(partners, totals, after);
        assertEquals(0, sek(settled, "a").due());
        assertEquals(18925, sek(settled, "a").received());
        assertEquals(17000, sek(settled, "a").capital());
        assertEquals(0, sek(settled, "b").due());
        assertEquals(13575, sek(settled, "b").received());
        assertEquals(1925, sek(settled, "b").profitShare());
    }
}
