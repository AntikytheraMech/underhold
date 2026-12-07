package io.github.antikytheramech.underhold.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Namespaced-ID patterns with {@code *} wildcards ("ns:path", "ns:*", "*:village_*"). */
public final class Glob {

    private Glob() {}

    /**
     * Compiles one entry. {@code *} matches any characters, including {@code :} and {@code /}.
     * Without a namespace, {@code minecraft:} is assumed. Matching is case-insensitive
     * because both entry and ID are lower-cased.
     */
    public static Pattern compile(String entry) {
        String e = entry.trim().toLowerCase(Locale.ROOT);
        if (!e.contains(":")) e = "minecraft:" + e;
        StringBuilder rx = new StringBuilder();
        String[] parts = e.split("\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) rx.append(".*");
            rx.append(Pattern.quote(parts[i]));
        }
        return Pattern.compile(rx.toString());
    }

    public static List<Pattern> compileAll(Collection<String> entries) {
        List<Pattern> out = new ArrayList<>();
        for (String e : entries) out.add(compile(e));
        return out;
    }

    public static boolean anyMatch(List<Pattern> patterns, String id) {
        String key = id.toLowerCase(Locale.ROOT);
        for (Pattern p : patterns) if (p.matcher(key).matches()) return true;
        return false;
    }
}
