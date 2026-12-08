package com.program.sim;

import com.program.player.RosterGenerator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PossessionEngineTest {

    private final PossessionEngine engine = new PossessionEngine();

    @Test
    void oneSeedAlwaysYieldsTheSameBoxScore() {
        GameResult first = engine.play(even("home", "Home", 65, GamePlan.balanced()), even("away", "Away", 65, GamePlan.balanced()), 1L);
        GameResult second = engine.play(even("home", "Home", 65, GamePlan.balanced()), even("away", "Away", 65, GamePlan.balanced()), 1L);
        assertEquals(first, second);
        assertBoxScoreAddsUp(first, "home");
        assertEquals(71, first.homeScore());
        assertEquals(63, first.awayScore());
        assertEquals(List.of(
                "Away rips off a 11-0 run."
        ), first.highlights());
        assertTrue(first.highlights().size() <= Balance.HIGHLIGHT_LIMIT);
        assertTrue(first.homeScore() >= 48 && first.homeScore() <= 110, "home " + first.homeScore());
        assertTrue(first.awayScore() >= 48 && first.awayScore() <= 110, "away " + first.awayScore());
    }

    @Test
    void theHomeTeamHasASlightLean() {
        int homeWins = 0;
        int homePoints = 0;
        int awayPoints = 0;
        for (int seed = 1; seed <= Balance.RATING_GAP_TEST_SEEDS; seed++) {
            GameResult result = engine.play(
                    even("home", "Home", 65, GamePlan.balanced()),
                    even("away", "Away", 65, GamePlan.balanced()),
                    seed
            );
            homePoints += result.homeScore();
            awayPoints += result.awayScore();
            if (result.homeScore() > result.awayScore()) {
                homeWins++;
            }
        }
        assertTrue(homePoints > awayPoints, "home " + homePoints + " away " + awayPoints);
        assertTrue(homeWins > Balance.RATING_GAP_TEST_SEEDS / 2, "home wins " + homeWins);
    }

    @Test
    void aBetterTeamWinsAtLeast150Of200NeutralGames() {
        SimTeam better = even("better", "Better", 70, GamePlan.balanced());
        SimTeam worse = even("worse", "Worse", 70 - Balance.RATING_GAP, GamePlan.balanced());
        int wins = 0;
        for (int seed = 1; seed <= Balance.RATING_GAP_TEST_SEEDS; seed++) {
            GameResult result = engine.play(better, worse, seed);
            assertBoxScoreAddsUp(result, "better");
            if (result.homeScore() > result.awayScore()) {
                wins++;
            }
        }
        assertTrue(wins >= Balance.RATING_GAP_WINS, "better team won " + wins + " of 200");
    }

    @Test
    void threePointPlanProducesMoreThreesThanRimPlan() {
        SimTeam roster = even("home", "Home", 64, GamePlan.balanced());
        SimTeam opponent = even("away", "Away", 64, GamePlan.balanced());
        int threesWithRim = 0;
        int threesWithThree = 0;
        for (int seed = 1; seed <= 80; seed++) {
            threesWithRim += threes(engine.play(withPlan(roster, new GamePlan(5, 1, Defense.DROP)), opponent, seed), "home");
            threesWithThree += threes(engine.play(withPlan(roster, new GamePlan(5, 10, Defense.DROP)), opponent, seed), "home");
        }
        assertTrue(threesWithThree > threesWithRim, "three plan " + threesWithThree + " rim plan " + threesWithRim);
    }

    @Test
    void aPlayerLeftOutOfTheMatrixDoesNotScore() {
        SimTeam home = even("home", "Home", 65, GamePlan.balanced());
        List<String> starters = home.players().subList(0, 5).stream().map(SimPlayer::id).toList();
        List<List<String>> regulation = new ArrayList<>();
        for (int segment = 0; segment < FloorPlan.SEGMENTS; segment++) {
            regulation.add(starters);
        }
        FloorPlan plan = new FloorPlan(regulation, starters, starters);
        SimTeam scripted = new SimTeam(home.id(), home.name(), home.players(), home.plan(), false, plan);
        GameResult result = engine.play(scripted, even("away", "Away", 65, GamePlan.balanced()), 3L);
        assertBoxScoreAddsUp(result, "home");
        for (BoxLine line : result.boxScore()) {
            if (!"home".equals(line.teamId()) || starters.contains(line.playerId())) {
                continue;
            }
            assertEquals(0, line.points(), line.playerId());
            assertEquals(0, line.minutes(), line.playerId());
        }
    }

    @Test
    void sliderAnchorsMatchThePresets() {
        assertEquals(Balance.PACE_SLOW, Balance.paceFactor(1), 0.0);
        assertEquals(1.0, Balance.paceFactor(5), 0.0);
        assertEquals(Balance.PACE_FAST, Balance.paceFactor(10), 0.0);
        assertEquals(Balance.RIM_RIM, Balance.planWeights(1)[0], 0.0);
        assertEquals(Balance.RIM_MID, Balance.planWeights(1)[1], 0.0);
        assertEquals(Balance.RIM_THREE, Balance.planWeights(1)[2], 0.0);
        assertEquals(Balance.BALANCED_RIM, Balance.planWeights(5)[0], 0.0);
        assertEquals(Balance.BALANCED_MID, Balance.planWeights(5)[1], 0.0);
        assertEquals(Balance.BALANCED_THREE, Balance.planWeights(5)[2], 0.0);
        assertEquals(Balance.THREE_RIM, Balance.planWeights(10)[0], 0.0);
        assertEquals(Balance.THREE_MID, Balance.planWeights(10)[1], 0.0);
        assertEquals(Balance.THREE_THREE, Balance.planWeights(10)[2], 0.0);
        for (int diet = 1; diet <= 10; diet++) {
            if (diet == 5) {
                continue;
            }
            assertTrue(Balance.planWeights(diet)[1] < Balance.BALANCED_MID, "midrange at " + diet);
        }
        assertTrue(Balance.CHEMISTRY_CAP < Balance.RATING_GAP);
    }

    @Test
    void scriptedPairsRecordOnlyMinutesActuallyShared() {
        SimTeam home = even("home", "Home", 65, GamePlan.balanced());
        List<String> withFirst = List.of("home-0", "home-2", "home-3", "home-4", "home-5");
        List<String> withSecond = List.of("home-1", "home-2", "home-3", "home-4", "home-5");
        List<List<String>> regulation = new ArrayList<>();
        for (int segment = 0; segment < FloorPlan.SEGMENTS; segment++) {
            regulation.add(segment % 2 == 0 ? withFirst : withSecond);
        }
        FloorPlan plan = new FloorPlan(regulation, withFirst, withFirst);
        SimTeam scripted = new SimTeam(home.id(), home.name(), home.players(), home.plan(), false, plan, home.sharedMinutes());
        GameResult result = engine.play(scripted, even("away", "Away", 65, GamePlan.balanced()), 4L);
        assertEquals(0, result.homeTogether().getOrDefault(SharedMinutes.key("home-0", "home-1"), 0));
        assertTrue(result.homeTogether().get(SharedMinutes.key("home-2", "home-3")) >= Balance.GAME_SECONDS);
        assertTrue(result.awayTogether().isEmpty());
    }

    @Test
    void minutesOverTheStaminaLineLowerThatPlayersOutput() {
        int fresh = pointsForStar(80);
        int tired = pointsForStar(20);
        assertTrue(tired < fresh, "tired " + tired + " fresh " + fresh);
    }

    private int pointsForStar(int stamina) {
        int total = 0;
        for (int seed = 1; seed <= 80; seed++) {
            SimTeam team = starred("home", "Home", stamina);
            GameResult result = engine.play(team, even("away", "Away", 60, GamePlan.balanced()), seed);
            for (BoxLine line : result.boxScore()) {
                if ("star".equals(line.playerId())) {
                    total += line.points();
                }
            }
        }
        return total;
    }

    private static int threes(GameResult result, String teamId) {
        int attempts = 0;
        for (BoxLine line : result.boxScore()) {
            if (teamId.equals(line.teamId())) {
                attempts += line.threesAttempted();
            }
        }
        return attempts;
    }

    private static void assertBoxScoreAddsUp(GameResult result, String homeId) {
        int home = 0;
        int away = 0;
        for (BoxLine line : result.boxScore()) {
            assertEquals(line.pointsFromShots(), line.points(), line.playerName());
            assertTrue(line.threesMade() <= line.fieldGoalsMade());
            assertTrue(line.threesAttempted() <= line.fieldGoalsAttempted());
            assertTrue(line.fieldGoalsMade() <= line.fieldGoalsAttempted());
            assertTrue(line.freeThrowsMade() <= line.freeThrowsAttempted());
            if (homeId.equals(line.teamId())) {
                home += line.points();
            } else {
                away += line.points();
            }
        }
        assertEquals(result.homeScore(), home, "home");
        assertEquals(result.awayScore(), away, "away");
    }

    static SimTeam even(String id, String name, int rating, GamePlan plan) {
        List<SimPlayer> players = new ArrayList<>();
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            Ratings ratings = new Ratings(rating, rating, rating, rating, rating, rating, rating, rating, 80, rating, rating);
            players.add(new SimPlayer(id + "-" + i, "Player " + i, id, RosterGenerator.positionAt(i), ratings, RosterGenerator.minutesAt(i)));
        }
        return new SimTeam(id, name, players, plan, false, null);
    }

    private static SimTeam withPlan(SimTeam team, GamePlan plan) {
        return new SimTeam(team.id(), team.name(), team.players(), plan, team.tactician(), team.floorPlan(), team.sharedMinutes());
    }

    private static SimTeam starred(String id, String name, int starStamina) {
        List<SimPlayer> players = new ArrayList<>();
        for (int i = 0; i < Balance.ROSTER_SIZE; i++) {
            boolean star = i == 0;
            int skill = star ? 84 : 48;
            int minutes = star ? 36 : (i < 9 ? 18 : (i == 9 ? 20 : 0));
            if (i > 0 && i < 9) {
                minutes = 16;
            }
            Ratings ratings = new Ratings(skill, skill, skill, skill, skill, skill, skill, skill, star ? starStamina : 80, skill, skill);
            players.add(new SimPlayer(star ? "star" : id + "-" + i, star ? "Star" : "Player " + i, id, RosterGenerator.positionAt(i), ratings, 0));
        }
        int[] minutes = minutesWithStarAt36();
        List<SimPlayer> withMinutes = new ArrayList<>();
        for (int i = 0; i < players.size(); i++) {
            SimPlayer player = players.get(i);
            withMinutes.add(new SimPlayer(player.id(), player.name(), player.teamId(), player.position(), player.ratings(), minutes[i]));
        }
        return new SimTeam(id, name, withMinutes, GamePlan.balanced(), false, null);
    }

    private static int[] minutesWithStarAt36() {
        int[] minutes = {36, 28, 26, 24, 22, 18, 16, 16, 14, 0, 0, 0, 0};
        int sum = 0;
        for (int minute : minutes) {
            sum += minute;
        }
        if (sum != Balance.MINUTES_TOTAL) {
            throw new IllegalStateException("star minutes sum to " + sum);
        }
        return minutes;
    }
}
