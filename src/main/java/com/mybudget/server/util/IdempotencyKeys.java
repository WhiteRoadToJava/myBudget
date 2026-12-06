package com.mybudget.server.util;

import java.util.regex.Pattern;

// The rules of the Idempotency-Key header. Pure, no database.
public final class IdempotencyKeys {

    public static final String HEADER = "Idempotency-Key";

    // a UUID from the app, or any short safe text
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{8,100}");

    private IdempotencyKeys() {
    }

    // only new records of a user (POST under /api/user/) are protected
    public static boolean applies(String method, String uri) {
        return "POST".equalsIgnoreCase(method) && uri != null && uri.startsWith("/api/user/");
    }

    public static boolean isValid(String key) {
        return key != null && KEY.matcher(key).matches();
    }

    // one key per user: two users can not see each other's answers
    public static String recordId(String username, String key) {
        return username + "|" + key;
    }

    // only a success is kept and given again; a refusal (402, 409, 429...) or an error
    // may go well later, so the same key is tried again then
    public static boolean keep(int httpStatus) {
        return httpStatus >= 200 && httpStatus < 300;
    }
}
