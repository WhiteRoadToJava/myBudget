package com.mybudget.server.services.project;

import com.mybudget.server.exeptions.DuplicateNameException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// One name once in a project's list of partners, clients, items or workers.
// "Ali", " ali " and "علي" / "عَلي" count as the same name; the app compares the same way (normalizeText).
public final class NameRules {

    private NameRules() {
    }

    public static String key(String name) {
        if (name == null) return "";
        return name.toLowerCase(Locale.ROOT)
                .replaceAll("[\\u064B-\\u0652\\u0670\\u0640]", "")
                .replaceAll("[أإآٱ]", "ا")
                .replace('ة', 'ه')
                .replace('ى', 'ي')
                .replaceAll("\\s+", " ")
                .trim();
    }

    // throws DuplicateNameException with the second name that repeats an earlier one
    public static void requireUnique(List<String> names) {
        Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (!seen.add(key(name))) throw new DuplicateNameException(name == null ? "" : name.trim());
        }
    }
}
