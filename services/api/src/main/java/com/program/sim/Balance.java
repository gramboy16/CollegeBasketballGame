package com.program.sim;

/**
 * Every tunable number in the game. The values match the build plan
 * unless the plan left the number unnamed, in which case the field comment says so.
 */
public final class Balance {

    public static final int POSSESSIONS_PER_TEAM = 68;
    public static final int GAME_SECONDS = 40 * 60;

    public static final double PACE_SLOW = 0.9;
    public static final double PACE_NEUTRAL = 1.0;
    public static final double PACE_FAST = 1.12;

    public static final double PLAN_WEIGHT = 0.70;
    public static final double TACTICIAN_PLAN_WEIGHT = 0.85;

    public static final double RIM_RIM = 0.62;
    public static final double RIM_MID = 0.18;
    public static final double RIM_THREE = 0.20;
    public static final double BALANCED_RIM = 0.42;
    public static final double BALANCED_MID = 0.22;
    public static final double BALANCED_THREE = 0.36;
    public static final double THREE_RIM = 0.28;
    public static final double THREE_MID = 0.12;
    public static final double THREE_THREE = 0.60;

    public static final double HOME_COURT = 3.5;
    /**
     * The plan starts this at 40, which makes a 15-point neutral favorite win about 70 percent.
     * 30 is the tuned value that clears the slice test: that favorite wins at least 150 of seeds 1–200.
     */
    public static final double LOGISTIC_DIVISOR = 30.0;
    public static final int SCORE_MEAN = 72;
    public static final double SCORE_SPREAD = 8.0;
    public static final int SCORE_MIN = 48;
    public static final int SCORE_MAX = 105;

    public static final int RATING_CENTER_BASE = 58;
    public static final int RATING_PER_PRESTIGE = 4;
    public static final int RATING_SPREAD = 8;
    public static final int RATING_MIN = 40;
    public static final int RATING_MAX = 86;

    public static final int ROSTER_SIZE = 13;
    public static final int SENIOR_COUNT = 3;
    public static final int JUNIOR_COUNT = 4;
    public static final int SOPHOMORE_COUNT = 3;
    public static final int FRESHMAN_COUNT = 3;
    public static final int MINUTES_TOTAL = 200;
    public static final int MAX_PLAYER_MINUTES = 40;

    public static final int RECRUITING_ACTIONS = 5;
    public static final int RECRUITER_ACTIONS = 6;
    public static final int SCHOLARSHIP_LIMIT = 13;

    public static final int JOB_SECURITY_START = 70;
    public static final int REPUTATION_START = 0;
    public static final int MORALE_START = 70;
    public static final int OPENING_SEASON_YEAR = 2026;
    public static final int NIL_PER_PRESTIGE = 20;

    public static final int STAMINA_THRESHOLD_BASE = 20;
    public static final int STAMINA_THRESHOLD_DIVISOR = 5;
    public static final int STAMINA_OVER_WINDOW = 8;
    public static final double STAMINA_FLOOR = 0.85;

    public static final int HIGHLIGHT_LIMIT = 12;
    public static final int RUN_POINTS = 8;
    public static final int BURST_POINTS = 8;
    public static final int BURST_WINDOW_SECONDS = 300;
    public static final int LAST_MINUTE_SECONDS = 60;

    /** Make rates when the shooter's rating matches the defense. Rim is easiest, midrange hardest. */
    public static final double MAKE_RIM = 0.60;
    public static final double MAKE_MID = 0.38;
    public static final double MAKE_THREE = 0.34;
    public static final double MAKE_PER_POINT = 0.0028;
    public static final double MAKE_MIN = 0.15;
    public static final double MAKE_MAX = 0.85;

    public static final double TURNOVER_BASE = 0.155;
    public static final double TURNOVER_PER_POINT = 0.0018;
    public static final double TURNOVER_PRESSURE = 0.045;
    public static final double TURNOVER_DROP = -0.025;
    public static final double TURNOVER_PACE = 0.05;
    public static final double TURNOVER_MIN = 0.06;
    public static final double TURNOVER_MAX = 0.32;

    public static final double FT_RATE_BASE = 0.20;
    public static final double FT_RATE_PRESSURE = 0.07;
    public static final double FT_RATE_DROP = -0.04;
    public static final double FT_RATE_MIN = 0.08;
    public static final double FT_RATE_MAX = 0.40;
    public static final double FT_PERCENT_AT_ANCHOR = 0.70;
    public static final double FT_PERCENT_PER_POINT = 0.003;
    public static final int FT_ANCHOR = 60;
    public static final int FREE_THROWS_PER_TRIP = 2;

    public static final double ORB_BASE = 0.27;
    public static final double ORB_PER_POINT = 0.002;
    public static final double ORB_MIN = 0.10;
    public static final double ORB_MAX = 0.45;

    public static final double STEAL_ON_TURNOVER = 0.55;
    public static final double BLOCK_ON_MISS = 0.09;
    public static final double ASSIST_AT_ANCHOR = 0.52;
    public static final double ASSIST_PER_POINT = 0.003;
    public static final int ASSIST_ANCHOR = 60;
    public static final double ASSIST_MIN = 0.25;
    public static final double ASSIST_MAX = 0.78;

    public static final double ROLE_PG = 1.20;
    public static final double ROLE_SG = 1.12;
    public static final double ROLE_SF = 1.00;
    public static final double ROLE_PF = 0.92;
    public static final double ROLE_C = 0.86;

    public static final int RATING_GAP_TEST_SEEDS = 200;
    public static final int RATING_GAP = 15;
    public static final int RATING_GAP_WINS = 150;

    /**
     * Rating points of chemistry at the high end, on one end of the floor.
     * Two signals share it. The whole cap stays under {@link #RATING_GAP}.
     */
    public static final double CHEMISTRY_CAP = 6.0;

    /** Shared minutes that fill the minutes signal for one pair. */
    public static final int CHEMISTRY_MINUTES_FULL = 800;

    /** Added to the steal chance per chemistry rating point. A full boost is a few points, not a new habit. */
    public static final double CHEMISTRY_STEAL_PER_POINT = 0.005;

    /**
     * Wingspan is height plus an offset in this range, in inches.
     * The offset is small, and it leans long, because a player is usually a little longer than he is tall.
     */
    public static final int WINGSPAN_OFFSET_MIN = -1;
    public static final int WINGSPAN_OFFSET_MAX = 5;

    /** One is the best recruit. A draw past this ceiling is stored with no rank. */
    public static final int RECRUIT_RANK_CEILING = 500;

    /** A rank at or below this is the top of the class. */
    public static final int RECRUIT_RANK_TOP = 50;

    /**
     * Chance of landing inside the ranked range, before the hometown state's talent weight scales it.
     * Prestige 1 starts at 0.15. Each point of prestige adds 0.08, so prestige 7 starts at 0.63.
     */
    public static final double RECRUIT_RANK_CHANCE_BASE = 0.07;
    public static final double RECRUIT_RANK_CHANCE_PER_PRESTIGE = 0.08;

    /**
     * How much of that chance remains when the state's weight is nothing next to the heaviest state.
     * A state as heavy as the heaviest keeps the whole chance.
     */
    public static final double RECRUIT_RANK_STATE_FLOOR = 0.30;

    /**
     * A second cut for a state below the talent baseline, after the weight has already scaled the chance.
     * Those players stay usually unranked, even on a strong roster.
     */
    public static final double RECRUIT_RANK_SPARSE_FACTOR = 0.40;

    /**
     * A state is below the baseline when its weight times this is still at most the heaviest weight.
     * On the shipped file the heaviest weight is 28, so 1 and 2 qualify. The District of Columbia is 3
     * and stays out, because that weight is low only from splitting the DMV across three codes.
     */
    public static final int RECRUIT_RANK_SPARSE_DIVISOR = 14;

    /**
     * Prestige 7 can draw rank 1. Each step of prestige below 7 starts the window this many places worse.
     * The plan left the step unnamed. Eight keeps a weak roster from the very top without closing it.
     */
    public static final int RECRUIT_RANK_PER_PRESTIGE_STEP = 8;

    private Balance() {
    }

    public static int ratingCenter(int prestige) {
        return RATING_CENTER_BASE + prestige * RATING_PER_PRESTIGE;
    }

    public static int nilBudget(int prestige) {
        return prestige * NIL_PER_PRESTIGE;
    }

    public static double paceFactor(int pace) {
        requireSlider(pace);
        if (pace == 5) {
            return PACE_NEUTRAL;
        }
        if (pace < 5) {
            return PACE_SLOW + (PACE_NEUTRAL - PACE_SLOW) * (pace - 1) / 4.0;
        }
        return PACE_NEUTRAL + (PACE_FAST - PACE_NEUTRAL) * (pace - 5) / 5.0;
    }

    /** Rim, midrange, three. Diet 5 is the balanced mix, and midrange is highest there. */
    public static double[] planWeights(int diet) {
        requireSlider(diet);
        if (diet == 1) {
            return new double[]{RIM_RIM, RIM_MID, RIM_THREE};
        }
        if (diet == 5) {
            return new double[]{BALANCED_RIM, BALANCED_MID, BALANCED_THREE};
        }
        if (diet == 10) {
            return new double[]{THREE_RIM, THREE_MID, THREE_THREE};
        }
        if (diet < 5) {
            double t = (diet - 1) / 4.0;
            return new double[]{lerp(RIM_RIM, BALANCED_RIM, t), lerp(RIM_MID, BALANCED_MID, t), lerp(RIM_THREE, BALANCED_THREE, t)};
        }
        double t = (diet - 5) / 5.0;
        return new double[]{lerp(BALANCED_RIM, THREE_RIM, t), lerp(BALANCED_MID, THREE_MID, t), lerp(BALANCED_THREE, THREE_THREE, t)};
    }

    private static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }

    private static void requireSlider(int value) {
        if (value < 1 || value > 10) {
            throw new IllegalArgumentException("slider is 1 to 10");
        }
    }

    public static double roleWeight(Position position) {
        return switch (position) {
            case PG -> ROLE_PG;
            case SG -> ROLE_SG;
            case SF -> ROLE_SF;
            case PF -> ROLE_PF;
            case C -> ROLE_C;
        };
    }

    public static double defenseTurnoverModifier(Defense defense) {
        return defense == Defense.PRESSURE ? TURNOVER_PRESSURE : TURNOVER_DROP;
    }

    public static double defenseFreeThrowModifier(Defense defense) {
        return defense == Defense.PRESSURE ? FT_RATE_PRESSURE : FT_RATE_DROP;
    }
}
