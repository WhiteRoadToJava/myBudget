package com.mybudget.server.services.project;

import com.mybudget.server.modules.enums.ProjectKind;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ProjectRulesTest {

    @Test
    void nameIsTrimmedAndNeeded() {
        assertEquals("Used car", ProjectRules.name("  Used car "));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.name("   "));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.name("x".repeat(ProjectRules.NAME_MAX + 1)));
    }

    @Test
    void kindDefaultsToMixed() {
        assertEquals(ProjectKind.MIXED, ProjectRules.kind(null));
        assertEquals(ProjectKind.SERVICE, ProjectRules.kind("service"));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.kind("SHIP"));
    }

    @Test
    void endNotBeforeStart() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        assertDoesNotThrow(() -> ProjectRules.dates(start, start));
        assertDoesNotThrow(() -> ProjectRules.dates(start, null));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.dates(start, start.minusDays(1)));
    }

    @Test
    void budgetNeedsACurrency() {
        assertNull(ProjectRules.budget(null, null));
        assertNull(ProjectRules.budget(0.0, null));
        assertEquals(5000.0, ProjectRules.budget(5000.0, "USD"));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.budget(5000.0, ""));
        assertThrows(IllegalArgumentException.class, () -> ProjectRules.budget(-1.0, "USD"));
    }

    @Test
    void emptyNotesAreNull() {
        assertNull(ProjectRules.notes("  "));
        assertEquals("by the lake", ProjectRules.notes(" by the lake "));
    }
}
