package com.mybudget.server.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WriteLimitsTest {

    // 29 Nov 2026 10:00 UTC
    private static final long NOW = 1_795_860_000_000L;

    @Test
    void aFewWritesAMinuteAreFine() {
        WriteLimits limits = new WriteLimits();
        for (int i = 0; i < WriteLimits.PER_MINUTE; i++) {
            assertEquals(0, limits.tryWrite("ali@x.com", NOW + i));
        }
    }

    @Test
    void tooManyInOneMinuteWait() {
        WriteLimits limits = new WriteLimits();
        for (int i = 0; i < WriteLimits.PER_MINUTE; i++) limits.tryWrite("ali@x.com", NOW);
        assertTrue(limits.tryWrite("ali@x.com", NOW + 1_000) > 0);
        // another user is not touched
        assertEquals(0, limits.tryWrite("sara@x.com", NOW + 1_000));
        // a minute later it works again
        assertEquals(0, limits.tryWrite("ali@x.com", NOW + 60_000));
    }

    @Test
    void aUserCanHaveAnotherDayLimit() {
        WriteLimits limits = new WriteLimits();
        long t = NOW;
        for (int i = 0; i < 5; i++) {
            assertEquals(0, limits.tryWrite("ali@x.com", t, 5));
            t += 3_000;
        }
        assertTrue(limits.tryWrite("ali@x.com", t, 5) > 0, "the 6th write waits with a limit of 5");
        // a higher limit (an admin raised it) lets the next ones through the same day
        assertEquals(0, limits.tryWrite("ali@x.com", t, 2000));
    }

    @Test
    void theDayHasItsOwnLimit() {
        WriteLimits limits = new WriteLimits();
        long t = NOW;
        for (int i = 0; i < WriteLimits.PER_DAY; i++) {
            // spread out so the minute limit never stops them
            assertEquals(0, limits.tryWrite("ali@x.com", t));
            t += 3_000;
        }
        long wait = limits.tryWrite("ali@x.com", t);
        assertTrue(wait > 0, "the 1001st write of the day waits");
        // the next day (UTC) starts again
        assertEquals(0, limits.tryWrite("ali@x.com", t + wait * 1000));
    }
}