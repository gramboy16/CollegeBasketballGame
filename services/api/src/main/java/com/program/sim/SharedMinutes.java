package com.program.sim;

import java.util.Map;

/** Minutes two players have shared on the floor this season, keyed by an unordered pair. */
public record SharedMinutes(Map<String, Integer> minutes) {

    public SharedMinutes {
        minutes = Map.copyOf(minutes);
    }

    public static SharedMinutes none() {
        return new SharedMinutes(Map.of());
    }

    public int between(String left, String right) {
        return minutes.getOrDefault(key(left, right), 0);
    }

    public static String key(String left, String right) {
        if (left.compareTo(right) <= 0) {
            return left + "|" + right;
        }
        return right + "|" + left;
    }
}
