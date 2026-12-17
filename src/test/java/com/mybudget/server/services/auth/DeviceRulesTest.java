package com.mybudget.server.services.auth;

import com.mybudget.server.modules.DeviceChallenge;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeviceRulesTest {
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private static DeviceChallenge challenge(String code, int attempts, Instant expiresAt) {
        DeviceChallenge c = new DeviceChallenge();
        c.setCodeHash(RefreshTokenRules.hash(code));
        c.setAttempts(attempts);
        c.setExpiresAt(expiresAt);
        c.setSentAt(NOW.minusSeconds(10));
        return c;
    }

    @Test
    void codesHaveSixDigits() {
        for (int i = 0; i < 200; i++) {
            assertTrue(DeviceRules.newCode().matches("\\d{6}"));
        }
    }

    @Test
    void theRightCodeIsAccepted() {
        DeviceChallenge c = challenge("012345", 0, NOW.plus(Duration.ofMinutes(5)));
        assertEquals(DeviceRules.CodeCheck.OK, DeviceRules.check(c, "012345", NOW));
        assertEquals(DeviceRules.CodeCheck.OK, DeviceRules.check(c, " 012 345 ", NOW));
        assertEquals(DeviceRules.CodeCheck.WRONG, DeviceRules.check(c, "012346", NOW));
    }

    @Test
    void anOldUsedOrUnknownCodeIsExpired() {
        assertEquals(DeviceRules.CodeCheck.EXPIRED, DeviceRules.check(null, "012345", NOW));
        DeviceChallenge old = challenge("012345", 0, NOW.minusSeconds(1));
        assertEquals(DeviceRules.CodeCheck.EXPIRED, DeviceRules.check(old, "012345", NOW));
        DeviceChallenge used = challenge("012345", 0, NOW.plus(Duration.ofMinutes(5)));
        used.setUsedAt(NOW.minusSeconds(3));
        assertEquals(DeviceRules.CodeCheck.EXPIRED, DeviceRules.check(used, "012345", NOW));
    }

    @Test
    void fiveWrongTriesEndTheChallenge() {
        DeviceChallenge c = challenge("012345", DeviceRules.MAX_ATTEMPTS, NOW.plus(Duration.ofMinutes(5)));
        assertEquals(DeviceRules.CodeCheck.TOO_MANY_ATTEMPTS, DeviceRules.check(c, "012345", NOW));
    }

    @Test
    void aNewCodeAtMostOnceAMinute() {
        DeviceChallenge c = challenge("012345", 0, NOW.plus(Duration.ofMinutes(5)));
        assertFalse(DeviceRules.canResend(c, NOW));
        assertTrue(DeviceRules.canResend(c, NOW.plusSeconds(60)));
    }

    @Test
    void theEmailIsShownMaskedAndTheDeviceByName() {
        assertEquals("s***@mail.se", DeviceRules.maskEmail("sara@mail.se"));
        assertEquals("Chrome on Android", DeviceRules.deviceName(
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"));
        assertEquals("Safari on iPhone", DeviceRules.deviceName(
                "Mozilla/5.0 (iPhone; CPU iPhone OS 18_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Mobile/15E148 Safari/604.1"));
        assertEquals("Edge on Windows", DeviceRules.deviceName(
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36 Edg/131.0"));
        assertEquals("Unknown device", DeviceRules.deviceName(null));
    }

    @Test
    void onlyTheAccountsVeryFirstDeviceSkipsTheCode() {
        Instant now = Instant.parse("2026-12-17T12:00:00Z");
        assertTrue(DeviceRules.isFirstDevice(null, 0));
        // already has a trusted device: a new one needs the code
        assertFalse(DeviceRules.isFirstDevice(null, 1));
        // signed out every device, or reset the password: the code again
        assertFalse(DeviceRules.isFirstDevice(now, 0));
        assertFalse(DeviceRules.isFirstDevice(now, 2));
    }
}