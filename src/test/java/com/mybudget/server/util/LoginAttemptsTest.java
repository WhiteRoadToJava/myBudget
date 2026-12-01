package com.mybudget.server.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LoginAttemptsTest {

    private static final long NOW = 1_795_860_000_000L;
    private static final long MINUTE = 60_000;

    @Test
    void aFewWrongPasswordsAreFine() {
        LoginAttempts attempts = new LoginAttempts();
        for (int i = 0; i < LoginAttempts.MAX_FAILURES - 1; i++) attempts.failed("ali@x.com", NOW);
        assertEquals(0, attempts.retryAfter("ali@x.com", NOW));
    }

    @Test
    void fiveWrongPasswordsLockTheEmailForFifteenMinutes() {
        LoginAttempts attempts = new LoginAttempts();
        for (int i = 0; i < LoginAttempts.MAX_FAILURES; i++) attempts.failed("ali@x.com", NOW + i * MINUTE);
        long wait = attempts.retryAfter("ali@x.com", NOW + 5 * MINUTE);
        // the oldest failure is 5 minutes old: 10 minutes left
        assertEquals(10 * 60, wait);
        // the case and spaces of the email do not matter
        assertTrue(attempts.retryAfter(" ALI@x.com ", NOW + 5 * MINUTE) > 0);
        // another email is not touched
        assertEquals(0, attempts.retryAfter("sara@x.com", NOW + 5 * MINUTE));
        assertEquals(0, attempts.retryAfter("ali@x.com", NOW + 15 * MINUTE));
    }

    @Test
    void theRightPasswordClearsTheCount() {
        LoginAttempts attempts = new LoginAttempts();
        for (int i = 0; i < LoginAttempts.MAX_FAILURES - 1; i++) attempts.failed("ali@x.com", NOW);
        attempts.succeeded("ali@x.com");
        attempts.failed("ali@x.com", NOW);
        assertEquals(0, attempts.retryAfter("ali@x.com", NOW));
    }

    @Test
    void oldFailuresAreForgotten() {
        LoginAttempts attempts = new LoginAttempts();
        for (int i = 0; i < LoginAttempts.MAX_FAILURES - 1; i++) attempts.failed("ali@x.com", NOW);
        attempts.failed("ali@x.com", NOW + 16 * MINUTE);
        assertEquals(0, attempts.retryAfter("ali@x.com", NOW + 16 * MINUTE));
    }

    @Test
    void theCaptchaIsNeededFromTheSecondWrongPassword() {
        LoginAttempts attempts = new LoginAttempts();
        assertFalse(attempts.needsCaptcha("ali@x.com", NOW));
        attempts.failed("ali@x.com", NOW);
        assertFalse(attempts.needsCaptcha("ali@x.com", NOW));
        attempts.failed("ali@x.com", NOW + MINUTE);
        assertTrue(attempts.needsCaptcha("ALI@x.com", NOW + MINUTE));
        // the failures get old: no CAPTCHA any more
        assertFalse(attempts.needsCaptcha("ali@x.com", NOW + LoginAttempts.WINDOW_MS + MINUTE));
        // a correct password clears it
        attempts.failed("sara@x.com", NOW);
        attempts.failed("sara@x.com", NOW);
        attempts.succeeded("sara@x.com");
        assertFalse(attempts.needsCaptcha("sara@x.com", NOW));
    }
}