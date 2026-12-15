package com.mybudget.server.util;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

// The refresh token cookie: HttpOnly (no JavaScript can read it), SameSite=Strict
// (never sent from another site), only on /api/auth (the other requests never carry it).
public final class AuthCookies {
    public static final String REFRESH = "refresh_token";
    // the 10-hour access cookie of the old login; only cleared now
    public static final String OLD_JWT = "jwt";
    public static final String PATH = "/api/auth";

    // a browser the user approved with the emailed code (one year)
    public static final String DEVICE = "device";

    private AuthCookies() {
    }

    public static ResponseCookie refresh(String raw, Duration lifetime, boolean secure) {
        return ResponseCookie.from(REFRESH, raw)
                .httpOnly(true)
                .secure(secure)
                .path(PATH)
                .maxAge(lifetime)
                .sameSite("Strict")
                .build();
    }

    public static ResponseCookie device(String raw, Duration lifetime, boolean secure) {
        return ResponseCookie.from(DEVICE, raw)
                .httpOnly(true)
                .secure(secure)
                .path(PATH)
                .maxAge(lifetime)
                .sameSite("Strict")
                .build();
    }

    public static ResponseCookie clearRefresh(boolean secure) {
        return ResponseCookie.from(REFRESH, "").httpOnly(true).secure(secure).path(PATH)
                .maxAge(0).sameSite("Strict").build();
    }

    public static ResponseCookie clearOldJwt(boolean secure) {
        return ResponseCookie.from(OLD_JWT, "").httpOnly(true).secure(secure).path("/")
                .maxAge(0).sameSite("Strict").build();
    }
}