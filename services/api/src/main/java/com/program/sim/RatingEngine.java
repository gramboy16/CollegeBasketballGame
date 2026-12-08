package com.program.sim;

/**
 * Fast engine for every game the user is not coaching.
 * Home margin starts at {@code homeRating - awayRating + 3.5} (the 3.5 is omitted on a neutral floor).
 * {@code p(home wins) = 1 / (1 + 10 ^ (-margin / divisor))}. The divisor lives in {@link Balance}.
 * A chemistry shift is added to each team's rating first, so the margin helps both ends.
 */
public final class RatingEngine {

    public RatingResult play(int homeRating, int awayRating, long seed, boolean neutral) {
        return play(homeRating, awayRating, 0, 0, seed, neutral);
    }

    public RatingResult play(int homeRating, int awayRating, double homeChemistry, double awayChemistry, long seed, boolean neutral) {
        return decide(adjust(homeRating, homeChemistry), adjust(awayRating, awayChemistry), seed, neutral);
    }

    private RatingResult decide(int homeRating, int awayRating, long seed, boolean neutral) {
        SeededRandom random = new SeededRandom(seed);
        boolean homeWins = random.chance(homeWinProbability(homeRating, awayRating, neutral));
        int first = drawScore(random);
        int second = drawScore(random);
        int high = Math.max(first, second);
        int low = Math.min(first, second);
        if (high == low) {
            if (high < Balance.SCORE_MAX) {
                high += 1;
            } else {
                low -= 1;
            }
        }
        if (homeWins) {
            return new RatingResult(high, low, true);
        }
        return new RatingResult(low, high, false);
    }

    public static double homeWinProbability(int homeRating, int awayRating, boolean neutral) {
        double margin = homeRating - awayRating + (neutral ? 0 : Balance.HOME_COURT);
        return 1.0 / (1.0 + Math.pow(10, -margin / Balance.LOGISTIC_DIVISOR));
    }

    public static double homeWinProbability(int homeRating, int awayRating, double homeChemistry, double awayChemistry, boolean neutral) {
        return homeWinProbability(adjust(homeRating, homeChemistry), adjust(awayRating, awayChemistry), neutral);
    }

    public static int adjust(int rating, double chemistry) {
        return rating + (int) Math.round(chemistry);
    }

    private static int drawScore(SeededRandom random) {
        double raw = Balance.SCORE_MEAN + random.nextGaussian() * Balance.SCORE_SPREAD;
        int score = (int) Math.round(raw);
        return Math.max(Balance.SCORE_MIN, Math.min(Balance.SCORE_MAX, score));
    }
}
