package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerAmount;
import com.mybudget.server.dto.project.PartnerBalance;
import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.modules.project.ProjectPartner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PartnerBalancesTest {

    // land with three partners, a third each: costs 7,000, sold for 13,000 → profit 6,000
    @Test
    void capitalShareReceivedAndDue() {
        List<ProjectPartner> partners = List.of(
                new ProjectPartner("a", "Ahmad", null, 33.33),
                new ProjectPartner("k", "Khaled", null, 33.33),
                new ProjectPartner("m", "Me", null, 33.34));
        List<ProjectTotal> totals = List.of(new ProjectTotal("USD", 13000, 7000, 6000));
        List<PartnerBalances.PartnerFlow> flows = List.of(
                new PartnerBalances.PartnerFlow("a", "USD", 3000, true),   // put in
                new PartnerBalances.PartnerFlow("a", "USD", 4000, false),  // paid out to him
                new PartnerBalances.PartnerFlow("k", "USD", 2500, true),
                new PartnerBalances.PartnerFlow("k", "USD", 500, true));   // seeds he paid himself

        List<PartnerBalance> balances = PartnerBalances.of(partners, totals, flows);

        assertEquals(new PartnerAmount("USD", 3000, 1999.8, 4000, 999.8), balances.get(0).amounts().get(0));
        assertEquals(new PartnerAmount("USD", 3000, 1999.8, 0, 4999.8), balances.get(1).amounts().get(0));
        assertEquals(new PartnerAmount("USD", 0, 2000.4, 0, 2000.4), balances.get(2).amounts().get(0));
    }

    @Test
    void aCurrencyOnlyInTheFlowsStillShows() {
        List<PartnerBalance> balances = PartnerBalances.of(
                List.of(new ProjectPartner("a", "Ahmad", null, 100.0)),
                List.of(),
                List.of(new PartnerBalances.PartnerFlow("a", "SEK", 1000, true)));
        assertEquals(List.of(new PartnerAmount("SEK", 1000, 0, 0, 1000)), balances.get(0).amounts());
    }
}