package com.mybudget.server.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// One spelling for every email: no spaces around it, small letters.
// "Ali@Gmail.com " and "ali@gmail.com" are the same account.
public final class Emails {

    private Emails() {
    }

    public static String normalize(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    // What the start-up fix does with the stored emails (usernames).
    // renames: stored spelling → small-letter spelling, for each one not yet in small letters;
    // conflicts: spellings left as they are because another account already has (or gets) that email.
    public record Plan(Map<String, String> renames, List<String> conflicts) {
    }

    public static Plan plan(Collection<String> usernames) {
        Set<String> taken = new HashSet<>();
        for (String u : usernames) {
            if (u != null && u.equals(normalize(u))) taken.add(u);
        }
        Map<String, String> renames = new LinkedHashMap<>();
        List<String> conflicts = new ArrayList<>();
        for (String u : usernames) {
            if (u == null) continue;
            String target = normalize(u);
            if (u.equals(target)) continue;
            if (!taken.add(target)) {
                conflicts.add(u);
                continue;
            }
            renames.put(u, target);
        }
        return new Plan(renames, conflicts);
    }
}