package com.program.game;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonScheduleTest {

    private static final List<String> LAKES = List.of("L0", "L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8", "L9");
    private static final List<String> OPPONENTS = List.of("O0", "O1", "O2", "O3", "O4", "O5", "O6", "O7");

    @Test
    void eachTeamEndsWithItsSeasonGames() {
        SeasonSchedule.Result result = schedule("L0");
        for (String team : LAKES) {
            int exhibition = 0;
            int nonConference = 0;
            int conference = 0;
            for (SeasonSchedule.Game game : result.games()) {
                if (!plays(game, team)) {
                    continue;
                }
                if (!game.countsInStandings()) {
                    exhibition++;
                } else if (LAKES.contains(game.homeId()) && LAKES.contains(game.awayId())) {
                    conference++;
                } else {
                    nonConference++;
                }
            }
            assertEquals(1, exhibition, team);
            assertEquals(8, nonConference, team);
            assertEquals(18, conference, team);
        }
        for (String team : OPPONENTS) {
            int counting = 0;
            int other = 0;
            for (SeasonSchedule.Game game : result.games()) {
                if (!plays(game, team)) {
                    continue;
                }
                assertTrue(LAKES.contains(game.homeId()) || LAKES.contains(game.awayId()));
                if (game.countsInStandings()) {
                    counting++;
                } else {
                    other++;
                }
            }
            assertEquals(10, counting, team);
            assertEquals(0, other, team);
        }
    }

    @Test
    void lakesPairsMeetTwiceWithHomeFlipped() {
        SeasonSchedule.Result result = schedule("L4");
        Map<String, List<SeasonSchedule.Game>> meetings = new HashMap<>();
        for (SeasonSchedule.Game game : result.games()) {
            if (!game.countsInStandings() || !bothLakes(game)) {
                continue;
            }
            meetings.computeIfAbsent(undirected(game.homeId(), game.awayId()), key -> new ArrayList<>()).add(game);
        }
        assertEquals(45, meetings.size());
        for (List<SeasonSchedule.Game> pair : meetings.values()) {
            assertEquals(2, pair.size());
            assertEquals(pair.get(0).homeId(), pair.get(1).awayId());
            assertEquals(pair.get(0).awayId(), pair.get(1).homeId());
        }
    }

    @Test
    void eachLakesTeamPlaysEachOpponentOnce() {
        SeasonSchedule.Result result = schedule("L0");
        Map<String, SeasonSchedule.Game> played = new HashMap<>();
        for (SeasonSchedule.Game game : result.games()) {
            if (bothLakes(game) || bothOpponents(game)) {
                continue;
            }
            assertTrue(game.countsInStandings());
            String lakesTeam = LAKES.contains(game.homeId()) ? game.homeId() : game.awayId();
            String opponent = OPPONENTS.contains(game.homeId()) ? game.homeId() : game.awayId();
            assertNull(played.put(lakesTeam + "|" + opponent, game));
            int lakesIndex = LAKES.indexOf(lakesTeam);
            int opponentIndex = OPPONENTS.indexOf(opponent);
            boolean lakesHosts = (lakesIndex + opponentIndex) % 2 == 0;
            assertEquals(lakesHosts, game.homeId().equals(lakesTeam));
        }
        assertEquals(80, played.size());
    }

    @Test
    void exhibitionGamesDoNotCount() {
        SeasonSchedule.Result result = schedule("L3");
        List<SeasonSchedule.Game> exhibitions = result.games().stream()
                .filter(game -> !game.countsInStandings())
                .toList();
        assertEquals(5, exhibitions.size());
        assertEquals(List.of("L0-L1", "L2-L3", "L4-L5", "L6-L7", "L8-L9"), directed(exhibitions));
        for (SeasonSchedule.Game game : exhibitions) {
            assertEquals(0, game.dayIndex());
            assertTrue(bothLakes(game));
        }
        assertEquals(170, result.games().stream().filter(SeasonSchedule.Game::countsInStandings).count());
    }

    @Test
    void seasonOpensOnTheFirstTuesdayOfNovember() {
        assertEquals(LocalDate.of(2026, 11, 3), SeasonSchedule.opensOn(2026));
        for (int year = 2024; year <= 2032; year++) {
            LocalDate opening = SeasonSchedule.opensOn(year);
            assertEquals(DayOfWeek.TUESDAY, opening.getDayOfWeek(), Integer.toString(year));
            assertEquals(11, opening.getMonthValue(), Integer.toString(year));
            assertTrue(opening.getDayOfMonth() <= 7, Integer.toString(year));
            assertEquals(year, opening.getYear(), Integer.toString(year));
        }
    }

    @Test
    void aTeamNeverPlaysTwiceOnADayAndRestsBetweenGames() {
        for (String user : LAKES) {
            SeasonSchedule.Result result = schedule(user);
            Map<String, List<Integer>> daysByTeam = new HashMap<>();
            Map<Integer, Integer> gamesOnDay = new HashMap<>();
            for (SeasonSchedule.Game game : result.games()) {
                daysByTeam.computeIfAbsent(game.homeId(), key -> new ArrayList<>()).add(game.dayIndex());
                daysByTeam.computeIfAbsent(game.awayId(), key -> new ArrayList<>()).add(game.dayIndex());
                gamesOnDay.merge(game.dayIndex(), 1, Integer::sum);
                if (game.userCoached()) {
                    int dow = Math.floorMod(game.dayIndex(), 7);
                    assertTrue(dow == 0 || dow == 4, user + " day " + game.dayIndex());
                }
            }
            assertEquals(5, gamesOnDay.get(0), user);
            for (Map.Entry<Integer, Integer> entry : gamesOnDay.entrySet()) {
                if (entry.getKey() != 0) {
                    assertTrue(entry.getValue() <= 3, user + " day " + entry.getKey() + " has " + entry.getValue());
                }
            }
            for (Map.Entry<String, List<Integer>> entry : daysByTeam.entrySet()) {
                List<Integer> sorted = new ArrayList<>(entry.getValue());
                sorted.sort(Integer::compareTo);
                assertEquals(sorted.size(), new HashSet<>(sorted).size(), user + " " + entry.getKey());
                for (int index = 1; index < sorted.size(); index++) {
                    assertTrue(
                            sorted.get(index) - sorted.get(index - 1) >= 2,
                            user + " " + entry.getKey() + " " + sorted
                    );
                }
            }
        }
    }

    @Test
    void aConferenceRoundIsNotFiveGamesOnOneDay() {
        for (String user : LAKES) {
            SeasonSchedule.Result result = schedule(user);
            assertEquals(175, result.games().size());
            for (int round = 0; round < 18; round++) {
                int from = 85 + round * 5;
                Set<Integer> days = new HashSet<>();
                for (int offset = 0; offset < 5; offset++) {
                    SeasonSchedule.Game game = result.games().get(from + offset);
                    assertTrue(game.countsInStandings(), user);
                    assertTrue(bothLakes(game), user);
                    days.add(game.dayIndex());
                }
                assertTrue(days.size() > 1, user + " round " + round + " " + days);
            }
        }
    }

    @Test
    void firstEventIsTheExhibitionGame() {
        for (String user : LAKES) {
            SeasonSchedule.Result result = schedule(user);
            SeasonSchedule.Event first = result.events().get(0);
            assertEquals(0, first.seq());
            assertEquals("GAME", first.kind());
            assertEquals(0, first.dayIndex());
            SeasonSchedule.Game opener = result.games().get(first.gameIndex());
            assertTrue(plays(opener, user));
            assertEquals(false, opener.countsInStandings());
            assertEquals(0, opener.dayIndex());

            int gameEvents = 0;
            int slate = 0;
            Map<Integer, List<SeasonSchedule.Event>> byDay = new HashMap<>();
            for (int index = 0; index < result.events().size(); index++) {
                SeasonSchedule.Event event = result.events().get(index);
                assertEquals(index, event.seq());
                byDay.computeIfAbsent(event.dayIndex(), day -> new ArrayList<>()).add(event);
                if ("GAME".equals(event.kind())) {
                    gameEvents++;
                    assertTrue(plays(result.games().get(event.gameIndex()), user));
                } else if ("SLATE".equals(event.kind())) {
                    slate++;
                    assertNull(event.gameIndex());
                } else {
                    throw new AssertionError(event.kind());
                }
            }

            Set<Integer> userDays = new HashSet<>();
            Set<Integer> otherDays = new HashSet<>();
            int userGames = 0;
            for (SeasonSchedule.Game game : result.games()) {
                boolean userCoached = plays(game, user);
                assertEquals(userCoached, game.userCoached());
                if (userCoached) {
                    assertTrue(userDays.add(game.dayIndex()));
                    userGames++;
                } else {
                    otherDays.add(game.dayIndex());
                }
            }
            assertEquals(27, userGames);
            assertEquals(userGames, gameEvents);
            assertEquals(otherDays.size(), slate);

            Set<Integer> gameDays = new HashSet<>();
            gameDays.addAll(userDays);
            gameDays.addAll(otherDays);
            assertEquals(gameDays, byDay.keySet());
            for (Map.Entry<Integer, List<SeasonSchedule.Event>> entry : byDay.entrySet()) {
                List<String> kinds = entry.getValue().stream().map(SeasonSchedule.Event::kind).toList();
                boolean userPlays = userDays.contains(entry.getKey());
                boolean othersPlay = otherDays.contains(entry.getKey());
                if (userPlays && othersPlay) {
                    assertEquals(List.of("GAME", "SLATE"), kinds);
                } else if (userPlays) {
                    assertEquals(List.of("GAME"), kinds);
                } else {
                    assertEquals(List.of("SLATE"), kinds);
                }
            }
        }
    }

    private static SeasonSchedule.Result schedule(String userTeamId) {
        return SeasonSchedule.schedule(LAKES, OPPONENTS, userTeamId);
    }

    private static boolean plays(SeasonSchedule.Game game, String team) {
        return game.homeId().equals(team) || game.awayId().equals(team);
    }

    private static boolean bothLakes(SeasonSchedule.Game game) {
        return LAKES.contains(game.homeId()) && LAKES.contains(game.awayId());
    }

    private static boolean bothOpponents(SeasonSchedule.Game game) {
        return OPPONENTS.contains(game.homeId()) && OPPONENTS.contains(game.awayId());
    }

    private static String undirected(String left, String right) {
        return left.compareTo(right) < 0 ? left + "|" + right : right + "|" + left;
    }

    private static List<String> directed(List<SeasonSchedule.Game> games) {
        List<String> lines = new ArrayList<>();
        for (SeasonSchedule.Game game : games) {
            lines.add(game.homeId() + "-" + game.awayId());
        }
        return lines;
    }
}
