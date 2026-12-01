package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerRequest;
import com.mybudget.server.modules.project.ProjectPartner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProjectPartnersTest {

    private static PartnerRequest partner(String id, String name, Double share) {
        PartnerRequest p = new PartnerRequest();
        p.setId(id);
        p.setName(name);
        p.setShare(share);
        return p;
    }

    @Test
    void sharesAddUpToAHundred() {
        List<ProjectPartner> partners = ProjectPartners.clean(List.of(
                partner(null, " Ahmad ", 50.0), partner("k", "Khaled", 25.0), partner(null, "Me", 25.0)));
        assertEquals(3, partners.size());
        assertEquals("Ahmad", partners.get(0).getName());
        assertNotNull(partners.get(0).getId());
        assertEquals("k", partners.get(1).getId());
        assertThrows(IllegalArgumentException.class,
                () -> ProjectPartners.clean(List.of(partner(null, "Ahmad", 50.0), partner(null, "Khaled", 40.0))));
    }

    @Test
    void noPartnersIsFine() {
        assertTrue(ProjectPartners.clean(null).isEmpty());
        assertTrue(ProjectPartners.clean(List.of()).isEmpty());
    }

    @Test
    void badPartnersAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ProjectPartners.clean(List.of(partner(null, " ", 100.0))));
        assertThrows(IllegalArgumentException.class, () -> ProjectPartners.clean(List.of(partner(null, "A", 0.0))));
        assertThrows(IllegalArgumentException.class,
                () -> ProjectPartners.clean(List.of(partner("x", "A", 50.0), partner("x", "B", 50.0))));
    }
}