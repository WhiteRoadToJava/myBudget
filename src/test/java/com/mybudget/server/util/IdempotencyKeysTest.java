package com.mybudget.server.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyKeysTest {

    @Test
    void onlyNewRecordsOfAUserAreProtected() {
        assertTrue(IdempotencyKeys.applies("POST", "/api/user/expense/add-expense"));
        assertTrue(IdempotencyKeys.applies("post", "/api/user/projects/p1/sales"));
        assertFalse(IdempotencyKeys.applies("PATCH", "/api/user/expense/update-expense/1"));
        assertFalse(IdempotencyKeys.applies("POST", "/api/auth/login"));
        assertFalse(IdempotencyKeys.applies("POST", null));
    }

    @Test
    void aKeyIsAShortSafeText() {
        assertTrue(IdempotencyKeys.isValid("6f1c2a8e-3b7d-4c1e-9f00-1a2b3c4d5e6f"));
        assertFalse(IdempotencyKeys.isValid("short"));
        assertFalse(IdempotencyKeys.isValid("has space in it"));
        assertFalse(IdempotencyKeys.isValid("a".repeat(101)));
        assertFalse(IdempotencyKeys.isValid(null));
    }

    @Test
    void eachUserHasTheirOwnKeys() {
        assertEquals("sara@mail.se|k-12345678", IdempotencyKeys.recordId("sara@mail.se", "k-12345678"));
    }

    @Test
    void onlyASuccessIsGivenAgain() {
        assertTrue(IdempotencyKeys.keep(200));
        assertTrue(IdempotencyKeys.keep(201));
        assertFalse(IdempotencyKeys.keep(400));
        assertFalse(IdempotencyKeys.keep(402));
        assertFalse(IdempotencyKeys.keep(429));
        assertFalse(IdempotencyKeys.keep(500));
    }
}
