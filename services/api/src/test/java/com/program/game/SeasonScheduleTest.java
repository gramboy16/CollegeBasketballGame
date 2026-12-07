package com.program.game;

import org.junit.jupiter.api.Test;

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
        assertEquals(
                List.of("L0-L1", "L2-L9", "L3-L8", "L4-L7", "L5-L6"),
                directed(onDay(result, dayOf(11)))
        );
        assertEquals(
                List.of("L0-L9", "L1-L8", "L2-L7", "L3-L6", "L4-L5"),
                directed(onDay(result, dayOf(12)))
        );
        assertEquals(
                List.of("L1-L0", "L9-L2", "L8-L3", "L7-L4", "L6-L5"),
                directed(onDay(result, dayOf(20)))
        );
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
        assertEquals(
                List.of("L0-O0", "L1-O1", "L2-O2", "L3-O3", "L4-O4", "L5-O5", "L6-O6", "L7-O7"),
                directed(onDay(result, dayOf(1)))
        );
        assertEquals(
                List.of("O0-L1", "O1-L2", "O2-L3", "O3-L4", "O4-L5", "O5-L6", "O6-L7", "O7-L8"),
                directed(onDay(result, dayOf(2)))
        );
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
    void dayIndexesFollowTheThreeFourRule() {
        SeasonSchedule.Result result = schedule("L0");
        List<Integer> days = new ArrayList<>();
        for (SeasonSchedule.Game game : result.games()) {
            if (days.isEmpty() || days.get(days.size() - 1) != game.dayIndex()) {
                assertTrue(days.isEmpty() || game.dayIndex() > days.get(days.size() - 1));
                days.add(game.dayIndex());
            }
        }
        assertEquals(29, days.size());
        for (int night = 0; night < days.size(); night++) {
            assertEquals(dayOf(night), days.get(night));
        }
        List<Integer> eventDays = new ArrayList<>();
        for (SeasonSchedule.Event event : result.events()) {
            if (eventDays.isEmpty() || eventDays.get(eventDays.size() - 1) != event.dayIndex()) {
                eventDays.add(event.dayIndex());
            }
        }
        assertEquals(days, eventDays);
    }

    @Test
    void firstEventIsPrep() {
        for (String user : LAKES) {
            SeasonSchedule.Result result = schedule(user);
            SeasonSchedule.Event first = result.events().get(0);
            assertEquals(0, first.seq());
            assertEquals("PREP", first.kind());
            assertEquals(0, first.dayIndex());
            SeasonSchedule.Game opener = result.games().get(first.gameIndex());
            assertTrue(plays(opener, user));
            assertEquals(false, opener.countsInStandings());

            int prep = 0;
            int gameEvents = 0;
            int slate = 0;
            Map<Integer, List<SeasonSchedule.Event>> byDay = new HashMap<>();
            for (int index = 0; index < result.events().size(); index++) {
                SeasonSchedule.Event event = result.events().get(index);
                assertEquals(index, event.seq());
                byDay.computeIfAbsent(event.dayIndex(), day -> new ArrayList<>()).add(event);
                if ("PREP".equals(event.kind())) {
                    prep++;
                    assertTrue(plays(result.games().get(event.gameIndex()), user));
                } else if ("GAME".equals(event.kind())) {
                    gameEvents++;
                    assertTrue(plays(result.games().get(event.gameIndex()), user));
                } else if ("SLATE".equals(event.kind())) {
                    slate++;
                    assertNull(event.gameIndex());
                } else {
                    throw new AssertionError(event.kind());
                }
            }
            assertEquals(27, prep);
            assertEquals(27, gameEvents);
            assertEquals(29, slate);

            Set<Integer> userDays = new HashSet<>();
            for (SeasonSchedule.Game game : result.games()) {
                boolean userCoached = plays(game, user);
                assertEquals(userCoached, game.userCoached());
                if (userCoached) {
                    assertTrue(userDays.add(game.dayIndex()));
                }
            }
            for (Map.Entry<Integer, List<SeasonSchedule.Event>> entry : byDay.entrySet()) {
                List<String> kinds = entry.getValue().stream().map(SeasonSchedule.Event::kind).toList();
                if (userDays.contains(entry.getKey())) {
                    assertEquals(List.of("PREP", "GAME", "SLATE"), kinds);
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

    private static List<SeasonSchedule.Game> onDay(SeasonSchedule.Result result, int day) {
        return result.games().stream().filter(game -> game.dayIndex() == day).toList();
    }

    private static List<String> directed(List<SeasonSchedule.Game> games) {
        List<String> lines = new ArrayList<>();
        for (SeasonSchedule.Game game : games) {
            lines.add(game.homeId() + "-" + game.awayId());
        }
        return lines;
    }

    private static int dayOf(int night) {
        int day = 0;
        for (int left = 0; left < night; left++) {
            day += left % 2 == 0 ? 3 : 4;
        }
        return day;
    }
}
