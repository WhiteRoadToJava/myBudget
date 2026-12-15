package com.mybudget.server.services.auth;

import com.mybudget.server.modules.RefreshToken;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

// The rules of a refresh token, without the database (so they can be tested alone).
public final class RefreshTokenRules {
    private static final SecureRandom RANDOM = new SecureRandom();

    // a token used again this soon after it was replaced is a second tab that refreshed
    // at the same moment, not a stolen copy: refused, but the login is not ended
    public static final Duration REUSE_GRACE = Duration.ofSeconds(30);

    public enum Check {
        VALID,
        // not known, expired, or from before the password changed: sign in again
        INVALID,
        // replaced a moment ago (two tabs at once): refuse this one only
        JUST_REPLACED,
        // replaced long ago and used again: it was copied. End the whole login (the family)
        REUSED
    }

    private RefreshTokenRules() {
    }

    // 32 random bytes, safe in a cookie
    public static String newRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // passwordChangedAt: null when never changed
    public static Check check(RefreshToken token, Instant now, Instant passwordChangedAt) {
        if (token == null) return Check.INVALID;
        if (token.getRevokedAt() != null) {
            return token.getRevokedAt().plus(REUSE_GRACE).isAfter(now) ? Check.JUST_REPLACED : Check.REUSED;
        }
        if (token.getExpiresAt() == null || !token.getExpiresAt().isAfter(now)) return Check.INVALID;
        if (passwordChangedAt != null && token.getCreatedAt() != null && token.getCreatedAt().isBefore(passwordChangedAt)) {
            return Check.INVALID;
        }
        return Check.VALID;
    }
}