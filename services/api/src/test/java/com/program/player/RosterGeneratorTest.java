package com.program.player;

import com.program.sim.Balance;
import com.program.sim.Position;
import com.program.sim.SeededRandom;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class RosterGeneratorTest {

    private static final Set<String> SPARSE = Set.of("AK", "ME", "MT", "ND", "SD", "VT", "WY");

    private final Places places = new PlacesReader().builtIn();

    @Test
    void rosterFollowsPrestigeSpreadAndClassCounts() {
        List<RosterGenerator.GeneratedPlayer> players = RosterGenerator.generate(99L, 6, places);
        assertEquals(Balance.ROSTER_SIZE, players.size());
        int seniors = 0;
        int juniors = 0;
        int sophomores = 0;
        int freshmen = 0;
        int minutes = 0;
        Set<String> names = new HashSet<>();
        int center = Balance.ratingCenter(6);
        for (RosterGenerator.GeneratedPlayer player : players) {
            minutes += player.minutes();
            assertTrue(names.add(player.name()));
            assertTrue(player.ratings().finishing() >= Balance.RATING_MIN);
            assertTrue(player.ratings().finishing() <= Balance.RATING_MAX);
            assertTrue(player.ratings().finishing() <= center + Balance.RATING_SPREAD);
            assertTrue(places.contains(player.state(), player.hometown()));
            RosterGenerator.SizeBand band = RosterGenerator.sizeBand(player.position());
            assertTrue(player.height() >= band.minHeight() && player.height() <= band.maxHeight());
            assertTrue(player.weight() >= band.minWeight() && player.weight() <= band.maxWeight());
            assertTrue(player.wingspan() >= player.height() + Balance.WINGSPAN_OFFSET_MIN);
            assertTrue(player.wingspan() <= player.height() + Balance.WINGSPAN_OFFSET_MAX);
            if (player.recruitingRank() != null) {
                assertTrue(player.recruitingRank() >= 1);
                assertTrue(player.recruitingRank() <= Balance.RECRUIT_RANK_CEILING);
                if (SPARSE.contains(player.state())) {
                    assertTrue(player.recruitingRank() > Balance.RECRUIT_RANK_TOP);
                }
            }
            switch (player.classYear()) {
                case SENIOR -> seniors++;
                case JUNIOR -> juniors++;
                case SOPHOMORE -> sophomores++;
                case FRESHMAN -> freshmen++;
            }
        }
        assertEquals(Balance.MINUTES_TOTAL, minutes);
        assertEquals(Balance.SENIOR_COUNT, seniors);
        assertEquals(Balance.JUNIOR_COUNT, juniors);
        assertEquals(Balance.SOPHOMORE_COUNT, sophomores);
        assertEquals(Balance.FRESHMAN_COUNT, freshmen);
        assertTrue(RosterGenerator.sizeBand(Position.PG).maxHeight() < RosterGenerator.sizeBand(Position.C).minHeight());
        assertTrue(RosterGenerator.sizeBand(Position.SG).maxHeight() < RosterGenerator.sizeBand(Position.C).minHeight());
        assertTrue(RosterGenerator.sizeBand(Position.PG).maxWeight() < RosterGenerator.sizeBand(Position.C).minWeight());
        assertEquals(players, RosterGenerator.generate(99L, 6, places));
    }

    @Test
    void openingMinutesFollowTheDepthChartStrings() {
        List<RosterGenerator.GeneratedPlayer> players = RosterGenerator.generate(99L, 6, places);
        Map<Position, Integer> seen = new EnumMap<>(Position.class);
        int minutes = 0;
        int first = 0;
        int second = 0;
        int third = 0;
        for (int i = 0; i < players.size(); i++) {
            RosterGenerator.GeneratedPlayer player = players.get(i);
            int occurrence = seen.merge(player.position(), 1, Integer::sum);
            assertEquals(RosterGenerator.positionAt(i), player.position());
            assertEquals(player.position(), player.chartPosition());
            assertEquals(occurrence, player.chartString());
            assertEquals(RosterGenerator.minutesForChartString(occurrence), player.minutes());
            assertEquals(RosterGenerator.minutesAt(i), player.minutes());
            minutes += player.minutes();
            switch (occurrence) {
                case 1 -> first++;
                case 2 -> second++;
                case 3 -> third++;
                default -> fail("depth " + occurrence);
            }
        }
        assertEquals(5, first);
        assertEquals(5, second);
        assertEquals(3, third);
        assertEquals(Balance.MINUTES_TOTAL, minutes);
    }

    @Test
    void aLongerCityListDoesNotMakeTheStateMoreCommon() {
        Places custom = new Places(List.of(
                new Places.State("CA", 5, List.of(
                        new Places.City("Los Angeles", 30),
                        new Places.City("Oakland", 1),
                        new Places.City("Fresno", 1),
                        new Places.City("Stockton", 1),
                        new Places.City("Bakersfield", 1)
                )),
                new Places.State("WY", 5, List.of(new Places.City("Cheyenne", 1)))
        ));
        int california = 0;
        int wyoming = 0;
        int losAngeles = 0;
        int fresno = 0;
        SeededRandom random = new SeededRandom(7);
        for (int i = 0; i < 4000; i++) {
            RosterGenerator.Hometown home = RosterGenerator.drawHometown(random, custom);
            if ("CA".equals(home.state())) {
                california++;
                if ("Los Angeles".equals(home.city())) {
                    losAngeles++;
                } else if ("Fresno".equals(home.city())) {
                    fresno++;
                }
            } else {
                wyoming++;
            }
        }
        assertTrue(california > 1600);
        assertTrue(wyoming > 1600);
        assertTrue(losAngeles > fresno * 8);
    }

    @Test
    void heavyStatesOutnumberTheSparseStates() {
        Map<String, Integer> states = new HashMap<>();
        Map<String, Integer> cities = new HashMap<>();
        int sparse = 0;
        int sparseRanked = 0;
        int sparseTop = 0;
        int capitalTop = 0;
        int californiaRanked = 0;
        int california = 0;
        for (long seed = 1; seed <= 2000; seed++) {
            for (RosterGenerator.GeneratedPlayer player : RosterGenerator.generate(seed, 7, places)) {
                states.merge(player.state(), 1, Integer::sum);
                cities.merge(player.state() + ":" + player.hometown(), 1, Integer::sum);
                if (SPARSE.contains(player.state())) {
                    sparse++;
                    if (player.recruitingRank() != null) {
                        sparseRanked++;
                        if (player.recruitingRank() <= Balance.RECRUIT_RANK_TOP) {
                            sparseTop++;
                        }
                    }
                }
                if ("DC".equals(player.state()) && player.recruitingRank() != null
                        && player.recruitingRank() <= Balance.RECRUIT_RANK_TOP) {
                    capitalTop++;
                }
                if ("CA".equals(player.state())) {
                    california++;
                    if (player.recruitingRank() != null) {
                        californiaRanked++;
                    }
                }
            }
        }
        for (String hotbed : List.of("CA", "TX", "FL", "IN")) {
            for (String rare : List.of("WY", "SD", "ME")) {
                assertTrue(states.getOrDefault(hotbed, 0) > states.getOrDefault(rare, 0), hotbed + " over " + rare);
            }
        }
        assertTrue(states.get("CA") > states.get("FL"));
        assertTrue(states.get("TX") > states.get("IN"));
        assertTrue(cities.get("CA:Los Angeles") > cities.getOrDefault("CA:Fresno", 0) * 4);
        assertTrue(cities.get("IN:Indianapolis") > cities.getOrDefault("IN:Marion", 0) * 5);
        assertTrue(sparseRanked * 4 < sparse);
        assertEquals(0, sparseTop);
        assertTrue(capitalTop > 0);
        assertTrue(california > 0);
        assertTrue(californiaRanked * 2 > california);
    }

    @Test
    void aHigherPrestigeDrawsMoreRankedPlayers() {
        int low = ranked(1);
        int high = ranked(7);
        assertTrue(high > low * 2, high + " ranked at prestige 7, " + low + " at prestige 1");
    }

    private int ranked(int prestige) {
        int ranked = 0;
        for (long seed = 1; seed <= 400; seed++) {
            for (RosterGenerator.GeneratedPlayer player : RosterGenerator.generate(seed, prestige, places)) {
                if (player.recruitingRank() != null) {
                    ranked++;
                }
            }
        }
        return ranked;
    }
}
