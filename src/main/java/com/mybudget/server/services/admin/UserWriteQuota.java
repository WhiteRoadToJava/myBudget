package com.mybudget.server.services.admin;

import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.UserRepository;
import com.mybudget.server.util.Quotas;
import com.mybudget.server.util.WriteLimits;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

// How many writes a day each user may make, for UserWriteLimitFilter.
// Read from the user's limits and kept a minute, so a write does not cost a database read;
// an admin's change is seen at once (forget).
@Component
@RequiredArgsConstructor
public class UserWriteQuota {
    private static final long KEEP_MS = 60_000;

    private final UserRepository userRepository;
    private final ConcurrentHashMap<String, Kept> kept = new ConcurrentHashMap<>();

    private record Kept(int perDay, long until) {
    }

    public int perDay(String username) {
        long now = System.currentTimeMillis();
        Kept k = kept.get(username);
        if (k != null && k.until() > now) return k.perDay();
        int perDay;
        try {
            User user = userRepository.findByUsername(username).orElse(null);
            perDay = Quotas.max(user, "writesPerDay");
        } catch (Exception e) {
            perDay = WriteLimits.PER_DAY;
        }
        kept.put(username, new Kept(perDay, now + KEEP_MS));
        return perDay;
    }

    public void forget(String username) {
        if (username != null) kept.remove(username);
    }
}