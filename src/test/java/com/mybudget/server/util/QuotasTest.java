package com.mybudget.server.util;

import com.mybudget.server.exeptions.QuotaExceededException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuotasTest {

    @Test
    void roomLeftPasses() {
        assertDoesNotThrow(() -> Quotas.checkRoom("accounts", 0, Quotas.ACCOUNTS));
        assertDoesNotThrow(() -> Quotas.checkRoom("accounts", Quotas.ACCOUNTS - 1, Quotas.ACCOUNTS));
    }

    @Test
    void fullThrowsWithWhatAndMax() {
        QuotaExceededException ex = assertThrows(QuotaExceededException.class,
                () -> Quotas.checkRoom("debts", Quotas.DEBTS, Quotas.DEBTS));
        assertEquals("debts", ex.getWhat());
        assertEquals(Quotas.DEBTS, ex.getMax());
    }

    @Test
    void overFullThrowsToo() {
        assertThrows(QuotaExceededException.class,
                () -> Quotas.checkRoom("schedules", Quotas.SCHEDULES + 5, Quotas.SCHEDULES));
    }
}