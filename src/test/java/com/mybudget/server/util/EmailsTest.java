package com.mybudget.server.util;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailsTest {

    @Test
    void oneSpellingForEveryEmail() {
        assertEquals("ali@gmail.com", Emails.normalize("  Ali@Gmail.COM "));
        assertEquals("ali@gmail.com", Emails.normalize("ali@gmail.com"));
        assertNull(Emails.normalize(null));
    }

    @Test
    void theStartUpFixRenamesOnlyWhatItCan() {
        Emails.Plan plan = Emails.plan(List.of("sara@x.se", "Omar@X.se", "Sara@X.se", "LINA@x.se", "lina@X.SE"));
        // Omar has no twin: renamed
        // Sara: "sara@x.se" already exists, so the capital spelling stays and is logged
        // Lina: two capital spellings of one email: the first is renamed, the second stays
        assertEquals(Map.of("Omar@X.se", "omar@x.se", "LINA@x.se", "lina@x.se"), plan.renames());
        assertEquals(List.of("Sara@X.se", "lina@X.SE"), plan.conflicts());
    }

    @Test
    void nothingToDoWhenAllAreSmall() {
        Emails.Plan plan = Emails.plan(List.of("a@b.se", "c@d.se"));
        assertTrue(plan.renames().isEmpty());
        assertTrue(plan.conflicts().isEmpty());
    }
}