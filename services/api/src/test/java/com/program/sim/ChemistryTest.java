package com.program.sim;

import com.program.game.PairMinutesRecord;
import com.program.player.RosterGenerator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChemistryTest {

    private static final int SEEDS = 60;

    private final PossessionEngine engine = new PossessionEngine();

    @Test
    void anArrivalCountsAsOneYearWithNoMinutesTogether() {
        assertEquals(1, Chemistry.programYears("SENIOR", "PORTAL"));
        assertEquals(1, Chemistry.programYears("SENIOR", "RECRUIT"));
        assertEquals(4, Chemistry.programYears("SENIOR", "INITIAL"));
        assertEquals(1, Chemistry.programYears("FRESHMAN", "INITIAL"));
        assertEquals(3, Chemistry.programYears("JUNIOR", "INITIAL"));
        SimTeam arrivals = group("home", "Home", 60, Chemistry.programYears("SENIOR", "PORTAL"), 0);
        assertEquals(0, Chemistry.rotation(arrivals.players(), arrivals.sharedMinutes()), 1e-9);
    }

    @Test
    void yearsAndSharedMinutesScoreMoreWithoutABlowout() {
        SimTeam together = group("home", "Home", 64, 4, Balance.CHEMISTRY_MINUTES_FULL);
        SimTeam apart = group("home", "Home", 64, 1, 0);
        SimTeam opponent = group("away", "Away", 64, 1, 0);
        SimTeam better = group("home", "Home", 64 + Balance.RATING_GAP, 1, 0);
        int familiar = 0;
        int strangers = 0;
        int talented = 0;
        for (int seed = 1; seed <= SEEDS; seed++) {
            familiar += engine.play(together, opponent, seed).homeScore();
            strangers += engine.play(apart, opponent, seed).homeScore();
            talented += engine.play(better, opponent, seed).homeScore();
        }
        assertTrue(familiar > strangers, "familiar " + familiar + " strangers " + strangers);
        assertTrue(familiar - strangers < talented - strangers, "chemistry " + (familiar - strangers) + " talent " + (talented - strangers));
    }

    @Test
    void theSameOffenseScoresFewerPointsAgainstAConnectedDefense() {
        SimTeam offense = group("home", "Home", 64, 1, 0);
        SimTeam connected = group("away", "Away", 64, 4, Balance.CHEMISTRY_MINUTES_FULL);
        SimTeam loose = group("away", "Away", 64, 1, 0);
        int againstConnected = 0;
        int againstLoose = 0;
        for (int seed = 1; seed <= SEEDS; seed++) {
            againstConnected += engine.play(offense, connected, seed).homeScore();
            againstLoose += engine.play(offense, loose, seed).homeScore();
        }
        assertTrue(againstConnected < againstLoose, "connected " + againstConnected + " loose " + againstLoose);
    }

    @Test
    void talentStillOutscoresTheHighestChemistry() {
        SimTeam talented = group("home", "Home", 70, 1, 0);
        SimTeam veterans = group("away", "Away", 70 - Balance.RATING_GAP, 4, Balance.CHEMISTRY_MINUTES_FULL);
        int freshmen = 0;
        int experienced = 0;
        for (int seed = 1; seed <= SEEDS; seed++) {
            GameResult result = engine.play(talented, veterans, seed);
            freshmen += result.homeScore();
            experienced += result.awayScore();
        }
        assertTrue(freshmen > experienced, "talented " + freshmen + " veterans " + experienced);
    }

    @Test
    void aChemistryShiftMovesTheRatingMarginAndStaysInsideTheTalentGap() {
        double even = RatingEngine.homeWinProbability(70, 70, true);
        double lifted = RatingEngine.homeWinProbability(70, 70, Balance.CHEMISTRY_CAP, 0, true);
        assertTrue(lifted > even);
        assertTrue(RatingEngine.homeWinProbability(75, 60, 0, Balance.CHEMISTRY_CAP, true) > 0.5);
        assertTrue(RatingEngine.adjust(60, Balance.CHEMISTRY_CAP) < 60 + Balance.RATING_GAP);
    }

    @Test
    void expectedOverlapUsesTheFortyMinuteGame() {
        assertEquals(24, PairMinutesRecord.expectedOverlap(32, 30));
        assertEquals(0, PairMinutesRecord.expectedOverlap(0, 32));
        assertEquals(0, PairMinutesRecord.expectedOverlap(32, 0));
    }

    private static SimTeam group(String id, String name, int rating, int years, int shared) {
        List<SimPlayer> players = new ArrayList<>();
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            Ratings ratings = new Ratings(rating, rating, rating, rating, rating, rating, rating, rating, 80, rating, rating);
            players.add(new SimPlayer(id + "-" + i, "Player " + i, id, RosterGenerator.positionAt(i), ratings, RosterGenerator.minutesAt(i), years));
        }
        Map<String, Integer> pairs = new HashMap<>();
        if (shared > 0) {
            for (int i = 0; i < players.size(); i++) {
                if (players.get(i).minutes() <= 0) {
                    continue;
                }
                for (int j = i + 1; j < players.size(); j++) {
                    if (players.get(j).minutes() <= 0) {
                        continue;
                    }
                    pairs.put(SharedMinutes.key(players.get(i).id(), players.get(j).id()), shared);
                }
            }
        }
        return new SimTeam(id, name, players, GamePlan.balanced(), false, null, new SharedMinutes(pairs));
    }
}
