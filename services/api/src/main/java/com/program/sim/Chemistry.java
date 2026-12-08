package com.program.sim;

import java.util.List;

/**
 * Years together plus minutes shared this season. The result is a rating-point
 * shift. Zero is the floor: freshmen, and anyone who just arrived, with no minutes together.
 */
public final class Chemistry {

    private Chemistry() {
    }

    /**
     * A future arrival counts as one year even when the class year says senior.
     * {@code INITIAL} uses the class year. {@code RECRUIT} and {@code PORTAL} are arrivals.
     */
    public static int programYears(String classYear, String origin) {
        if ("RECRUIT".equals(origin) || "PORTAL".equals(origin)) {
            return 1;
        }
        return switch (classYear) {
            case "FRESHMAN" -> 1;
            case "SOPHOMORE" -> 2;
            case "JUNIOR" -> 3;
            case "SENIOR" -> 4;
            default -> throw new IllegalArgumentException(classYear);
        };
    }

    /** The five on the floor. Each pair counts once. */
    public static double lineup(List<SimPlayer> group, SharedMinutes shared) {
        if (group.size() < 2) {
            return 0;
        }
        double total = 0;
        int pairs = 0;
        for (int i = 0; i < group.size(); i++) {
            for (int j = i + 1; j < group.size(); j++) {
                total += pairShift(group.get(i), group.get(j), shared);
                pairs++;
            }
        }
        return total / pairs;
    }

    /** One team number. Pairs are weighted by planned minutes, and a player with no minutes is left out. */
    public static double rotation(List<SimPlayer> players, SharedMinutes shared) {
        double weighted = 0;
        double weight = 0;
        for (int i = 0; i < players.size(); i++) {
            SimPlayer left = players.get(i);
            if (left.minutes() <= 0) {
                continue;
            }
            for (int j = i + 1; j < players.size(); j++) {
                SimPlayer right = players.get(j);
                if (right.minutes() <= 0) {
                    continue;
                }
                double pairWeight = (double) left.minutes() * right.minutes();
                weighted += pairWeight * pairShift(left, right, shared);
                weight += pairWeight;
            }
        }
        if (weight == 0) {
            return 0;
        }
        return weighted / weight;
    }

    static double pairShift(SimPlayer left, SimPlayer right, SharedMinutes shared) {
        double years = Math.min(left.years(), right.years());
        double yearSignal = clamp((years - 1.0) / 3.0);
        double minuteSignal = clamp(shared.between(left.id(), right.id()) / (double) Balance.CHEMISTRY_MINUTES_FULL);
        return (yearSignal + minuteSignal) * (Balance.CHEMISTRY_CAP / 2.0);
    }

    private static double clamp(double signal) {
        return Math.max(0, Math.min(1, signal));
    }
}
