package com.program.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RatingEngineTest {

    private final RatingEngine engine = new RatingEngine();

    @Test
    void winProbabilityMatchesTheFormula() {
        double expected = 1.0 / (1.0 + Math.pow(10, -15.0 / Balance.LOGISTIC_DIVISOR));
        assertEquals(expected, RatingEngine.homeWinProbability(75, 60, true), 1e-12);
        double home = 1.0 / (1.0 + Math.pow(10, -(15.0 + Balance.HOME_COURT) / Balance.LOGISTIC_DIVISOR));
        assertEquals(home, RatingEngine.homeWinProbability(75, 60, false), 1e-12);
    }

    @Test
    void oneSeedAlwaysYieldsTheSameScore() {
        RatingResult first = engine.play(70, 60, 7L, true);
        RatingResult second = engine.play(70, 60, 7L, true);
        assertEquals(first, second);
        assertTrue(first.homeScore() >= Balance.SCORE_MIN && first.homeScore() <= Balance.SCORE_MAX);
        assertTrue(first.awayScore() >= Balance.SCORE_MIN && first.awayScore() <= Balance.SCORE_MAX);
        assertTrue(first.homeScore() != first.awayScore());
        if (first.homeWon()) {
            assertTrue(first.homeScore() > first.awayScore());
        } else {
            assertTrue(first.awayScore() > first.homeScore());
        }
    }

    @Test
    void aTeamFifteenRatingPointsBetterWinsAtLeast150NeutralGames() {
        int wins = 0;
        for (int seed = 1; seed <= Balance.RATING_GAP_TEST_SEEDS; seed++) {
            RatingResult result = engine.play(75, 60, seed, true);
            if (result.homeWon()) {
                wins++;
            }
        }
        assertTrue(wins >= Balance.RATING_GAP_WINS, "better team won " + wins + " of 200");
    }
}
