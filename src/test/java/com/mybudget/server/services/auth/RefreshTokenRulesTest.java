package com.mybudget.server.services.auth;

import com.mybudget.server.modules.RefreshToken;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefreshTokenRulesTest {
    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");

    private static RefreshToken token(Instant createdAt, Instant expiresAt, Instant revokedAt) {
        RefreshToken t = new RefreshToken();
        t.setCreatedAt(createdAt);
        t.setExpiresAt(expiresAt);
        t.setRevokedAt(revokedAt);
        t.setFamilyId("f1");
        return t;
    }

    @Test
    void aFreshTokenIsValid() {
        RefreshToken t = token(NOW.minus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(29)), null);
        assertEquals(RefreshTokenRules.Check.VALID, RefreshTokenRules.check(t, NOW, null));
    }

    @Test
    void anUnknownOrExpiredTokenIsInvalid() {
        assertEquals(RefreshTokenRules.Check.INVALID, RefreshTokenRules.check(null, NOW, null));
        RefreshToken expired = token(NOW.minus(Duration.ofDays(31)), NOW.minusSeconds(1), null);
        assertEquals(RefreshTokenRules.Check.INVALID, RefreshTokenRules.check(expired, NOW, null));
    }

    @Test
    void aTokenFromBeforeThePasswordChangeIsInvalid() {
        RefreshToken t = token(NOW.minus(Duration.ofDays(2)), NOW.plus(Duration.ofDays(28)), null);
        assertEquals(RefreshTokenRules.Check.INVALID, RefreshTokenRules.check(t, NOW, NOW.minus(Duration.ofDays(1))));
        assertEquals(RefreshTokenRules.Check.VALID, RefreshTokenRules.check(t, NOW, NOW.minus(Duration.ofDays(3))));
    }

    @Test
    void aTokenReplacedAMomentAgoIsASecondTabNotATheft() {
        RefreshToken t = token(NOW.minus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(29)), NOW.minusSeconds(5));
        assertEquals(RefreshTokenRules.Check.JUST_REPLACED, RefreshTokenRules.check(t, NOW, null));
    }

    @Test
    void aTokenReplacedLongAgoAndUsedAgainWasCopied() {
        RefreshToken t = token(NOW.minus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(29)), NOW.minus(Duration.ofMinutes(20)));
        assertEquals(RefreshTokenRules.Check.REUSED, RefreshTokenRules.check(t, NOW, null));
    }

    @Test
    void tokensAreRandomAndOnlyTheirHashIsKept() {
        String a = RefreshTokenRules.newRawToken();
        String b = RefreshTokenRules.newRawToken();
        assertNotEquals(a, b);
        assertTrue(a.length() >= 43);
        assertEquals(64, RefreshTokenRules.hash(a).length());
        assertEquals(RefreshTokenRules.hash(a), RefreshTokenRules.hash(a));
        assertNotEquals(a, RefreshTokenRules.hash(a));
    }
}