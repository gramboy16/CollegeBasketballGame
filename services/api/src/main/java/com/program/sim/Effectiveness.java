package com.program.sim;

public final class Effectiveness {

    private Effectiveness() {
    }

    /** Comfort threshold in minutes: {@code 20 + stamina / 5}. */
    public static int threshold(int stamina) {
        return Balance.STAMINA_THRESHOLD_BASE + stamina / Balance.STAMINA_THRESHOLD_DIVISOR;
    }

    /**
     * 1.0 at or under the threshold, falling linearly to {@link Balance#STAMINA_FLOOR}
     * at eight minutes over, and staying there past that.
     */
    public static double factor(int stamina, int minutes) {
        double over = minutes - threshold(stamina);
        if (over <= 0) {
            return 1.0;
        }
        double slope = (1.0 - Balance.STAMINA_FLOOR) / Balance.STAMINA_OVER_WINDOW;
        return Math.max(Balance.STAMINA_FLOOR, 1.0 - slope * over);
    }
}
