package com.mybudget.server.services.auth;

import com.mybudget.server.modules.DeviceChallenge;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

// The rules of the new-device code, without the database (so they can be tested alone).
public final class DeviceRules {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static final Duration CODE_LIFETIME = Duration.ofMinutes(10);
    public static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    public static final int MAX_ATTEMPTS = 5;

    public enum CodeCheck { OK, WRONG, EXPIRED, TOO_MANY_ATTEMPTS }

    private DeviceRules() {
    }

    // the account never trusted a device (its very first sign-in): no email code is needed.
    // Not after "sign out every device" or a password reset (firstDeviceTrustedAt is kept).
    public static boolean isFirstDevice(Instant firstDeviceTrustedAt, long trustedDevices) {
        return firstDeviceTrustedAt == null && trustedDevices == 0;
    }

    // 000000 to 999999, the leading zeros kept
    public static String newCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    // a used, unknown or old challenge is EXPIRED: sign in again for a new code
    public static CodeCheck check(DeviceChallenge challenge, String code, Instant now) {
        if (challenge == null || challenge.getUsedAt() != null
                || challenge.getExpiresAt() == null || !challenge.getExpiresAt().isAfter(now)) {
            return CodeCheck.EXPIRED;
        }
        if (challenge.getAttempts() >= MAX_ATTEMPTS) return CodeCheck.TOO_MANY_ATTEMPTS;
        String typed = code == null ? "" : code.replaceAll("\\s", "");
        return RefreshTokenRules.hash(typed).equals(challenge.getCodeHash()) ? CodeCheck.OK : CodeCheck.WRONG;
    }

    public static boolean canResend(DeviceChallenge challenge, Instant now) {
        return challenge.getSentAt() == null || !challenge.getSentAt().plus(RESEND_COOLDOWN).isAfter(now);
    }

    // a***@gmail.com: the page shows where the code went without giving the whole address
    public static String maskEmail(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        if (at <= 0) return email;
        return email.charAt(0) + "***" + email.substring(at);
    }

    // a short name for the device, from its User-Agent: "Chrome on Windows"
    public static String deviceName(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) return "Unknown device";
        String ua = userAgent.toLowerCase(Locale.ROOT);
        String browser = ua.contains("edg/") ? "Edge"
                : ua.contains("opr/") || ua.contains("opera") ? "Opera"
                  : ua.contains("samsungbrowser") ? "Samsung Internet"
                    : ua.contains("firefox") || ua.contains("fxios") ? "Firefox"
                      : ua.contains("chrome") || ua.contains("crios") ? "Chrome"
                        : ua.contains("safari") ? "Safari"
                          : "Browser";
        String system = ua.contains("android") ? "Android"
                : ua.contains("iphone") ? "iPhone"
                  : ua.contains("ipad") ? "iPad"
                    : ua.contains("windows") ? "Windows"
                      : ua.contains("mac os") || ua.contains("macintosh") ? "Mac"
                        : ua.contains("linux") ? "Linux"
                          : "";
        return system.isEmpty() ? browser : browser + " on " + system;
    }
}