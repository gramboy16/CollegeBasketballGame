package com.program.game;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Full season pairings for ten Lakes teams and eight non-conference opponents.
 * Day 0 is the opening Tuesday. A round is spread across the week, at most
 * three games on a day, except the exhibition, which shares opening day.
 */
public final class SeasonSchedule {

    private static final int LAKES = 10;
    private static final int OPPONENTS = 8;
    private static final int DAY_CAP = 3;
    private static final int GAP = 2;

    private SeasonSchedule() {
    }

    /** First Tuesday of November. 2026 opens on 2026-11-03. */
    public static LocalDate opensOn(int year) {
        LocalDate novemberFirst = LocalDate.of(year, 11, 1);
        int shift = (DayOfWeek.TUESDAY.getValue() - novemberFirst.getDayOfWeek().getValue() + 7) % 7;
        return novemberFirst.plusDays(shift);
    }

    public static Result schedule(List<String> lakes, List<String> opponents, String userTeamId) {
        if (lakes.size() != LAKES || opponents.size() != OPPONENTS) {
            throw new IllegalArgumentException("A season needs 10 conference teams and 8 opponents.");
        }
        List<Game> games = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        Placer placer = new Placer();
        addRound(games, placer, exhibition(lakes), userTeamId, true);
        for (int round = 0; round < LAKES; round++) {
            addRound(games, placer, nonConference(lakes, opponents, round), userTeamId, false);
        }
        List<Pairing> conference = conference(lakes);
        int gamesPerRound = LAKES / 2;
        for (int round = 0; round < (LAKES - 1) * 2; round++) {
            int from = round * gamesPerRound;
            addRound(games, placer, conference.subList(from, from + gamesPerRound), userTeamId, false);
        }
        addEvents(games, events);
        return new Result(games, events);
    }

    public record Game(
            String homeId,
            String awayId,
            boolean countsInStandings,
            boolean userCoached,
            int dayIndex
    ) {
    }

    public record Event(int seq, String kind, Integer gameIndex, int dayIndex) {
    }

    public record Result(List<Game> games, List<Event> events) {
        public Result {
            games = List.copyOf(games);
            events = List.copyOf(events);
        }
    }

    private record Pairing(String homeId, String awayId, boolean countsInStandings) {
    }

    private static void addRound(
            List<Game> games,
            Placer placer,
            List<Pairing> pairings,
            String userTeamId,
            boolean exhibition
    ) {
        int[] days = placer.assign(pairings, userTeamId, exhibition);
        for (int index = 0; index < pairings.size(); index++) {
            Pairing pairing = pairings.get(index);
            boolean userCoached = pairing.homeId().equals(userTeamId) || pairing.awayId().equals(userTeamId);
            games.add(new Game(
                    pairing.homeId(),
                    pairing.awayId(),
                    pairing.countsInStandings(),
                    userCoached,
                    days[index]
            ));
        }
    }

    private static void addEvents(List<Game> games, List<Event> events) {
        Map<Integer, List<Integer>> byDay = new TreeMap<>();
        for (int index = 0; index < games.size(); index++) {
            byDay.computeIfAbsent(games.get(index).dayIndex(), day -> new ArrayList<>()).add(index);
        }
        for (Map.Entry<Integer, List<Integer>> entry : byDay.entrySet()) {
            Integer userGame = null;
            boolean others = false;
            for (int index : entry.getValue()) {
                if (games.get(index).userCoached()) {
                    userGame = index;
                } else {
                    others = true;
                }
            }
            int day = entry.getKey();
            if (userGame != null) {
                events.add(new Event(events.size(), "GAME", userGame, day));
            }
            if (others) {
                events.add(new Event(events.size(), "SLATE", null, day));
            }
        }
    }

    private static List<Pairing> exhibition(List<String> lakes) {
        List<Pairing> pairings = new ArrayList<>();
        for (int index = 0; index < lakes.size(); index += 2) {
            pairings.add(new Pairing(lakes.get(index), lakes.get(index + 1), false));
        }
        return pairings;
    }

    private static List<Pairing> nonConference(List<String> lakes, List<String> opponents, int round) {
        List<Pairing> pairings = new ArrayList<>();
        for (int opponentIndex = 0; opponentIndex < opponents.size(); opponentIndex++) {
            int lakesIndex = (round + opponentIndex) % lakes.size();
            String lakesTeam = lakes.get(lakesIndex);
            String opponent = opponents.get(opponentIndex);
            if ((lakesIndex + opponentIndex) % 2 == 0) {
                pairings.add(new Pairing(lakesTeam, opponent, true));
            } else {
                pairings.add(new Pairing(opponent, lakesTeam, true));
            }
        }
        return pairings;
    }

    private static List<Pairing> conference(List<String> lakes) {
        int[] circle = new int[lakes.size()];
        for (int index = 0; index < circle.length; index++) {
            circle[index] = index;
        }
        List<int[]> firstHalf = new ArrayList<>();
        for (int round = 0; round < 9; round++) {
            firstHalf.add(new int[]{circle[0], circle[1]});
            firstHalf.add(new int[]{circle[2], circle[9]});
            firstHalf.add(new int[]{circle[3], circle[8]});
            firstHalf.add(new int[]{circle[4], circle[7]});
            firstHalf.add(new int[]{circle[5], circle[6]});
            int last = circle[9];
            for (int index = 9; index > 1; index--) {
                circle[index] = circle[index - 1];
            }
            circle[1] = last;
        }
        List<Pairing> pairings = new ArrayList<>();
        for (int[] sides : firstHalf) {
            pairings.add(new Pairing(lakes.get(sides[0]), lakes.get(sides[1]), true));
        }
        for (int[] sides : firstHalf) {
            pairings.add(new Pairing(lakes.get(sides[1]), lakes.get(sides[0]), true));
        }
        return pairings;
    }

    private static final class Placer {

        private final Map<String, Integer> lastPlayed = new HashMap<>();
        private final Map<Integer, Integer> gamesOnDay = new HashMap<>();
        private final Map<Integer, Set<String>> teamsOnDay = new HashMap<>();

        private int[] assign(List<Pairing> pairings, String userTeamId, boolean exhibition) {
            int[] days = new int[pairings.size()];
            if (exhibition) {
                for (int index = 0; index < pairings.size(); index++) {
                    days[index] = 0;
                    mark(pairings.get(index), 0);
                }
                return days;
            }
            boolean[] placed = new boolean[pairings.size()];
            int userIndex = -1;
            for (int index = 0; index < pairings.size(); index++) {
                Pairing pairing = pairings.get(index);
                if (pairing.homeId().equals(userTeamId) || pairing.awayId().equals(userTeamId)) {
                    userIndex = index;
                    break;
                }
            }
            int weekStart;
            if (userIndex >= 0) {
                int day = nextPreferred(pairings.get(userIndex));
                days[userIndex] = day;
                placed[userIndex] = true;
                mark(pairings.get(userIndex), day);
                weekStart = day - Math.floorMod(day, 7);
            } else {
                int earliest = Integer.MAX_VALUE;
                for (Pairing pairing : pairings) {
                    earliest = Math.min(earliest, earliestDay(pairing));
                }
                weekStart = earliest - Math.floorMod(earliest, 7);
            }
            int week = weekStart;
            while (!done(placed)) {
                int before = countPlaced(placed);
                for (int day = week; day <= week + 6; day++) {
                    fillDay(pairings, days, placed, day);
                }
                if (countPlaced(placed) == before && week > 500) {
                    throw new IllegalStateException("A round did not fit on the calendar.");
                }
                week += 7;
            }
            return days;
        }

        private int nextPreferred(Pairing pairing) {
            int day = earliestDay(pairing);
            while (day < 500) {
                int dow = Math.floorMod(day, 7);
                if ((dow == 0 || dow == 4) && canPlace(pairing, day)) {
                    return day;
                }
                day++;
            }
            throw new IllegalStateException("No day for the user's game.");
        }

        private void fillDay(List<Pairing> pairings, int[] days, boolean[] placed, int day) {
            boolean placedOne = true;
            while (placedOne && gamesOnDay.getOrDefault(day, 0) < DAY_CAP) {
                placedOne = false;
                for (int index = 0; index < pairings.size(); index++) {
                    if (placed[index] || !canPlace(pairings.get(index), day)) {
                        continue;
                    }
                    days[index] = day;
                    placed[index] = true;
                    mark(pairings.get(index), day);
                    placedOne = true;
                    break;
                }
            }
        }

        private boolean canPlace(Pairing pairing, int day) {
            if (gamesOnDay.getOrDefault(day, 0) >= DAY_CAP) {
                return false;
            }
            return free(pairing.homeId(), day) && free(pairing.awayId(), day);
        }

        private boolean free(String team, int day) {
            Integer last = lastPlayed.get(team);
            if (last != null && day - last < GAP) {
                return false;
            }
            Set<String> teams = teamsOnDay.get(day);
            return teams == null || !teams.contains(team);
        }

        private int earliestDay(Pairing pairing) {
            return Math.max(earliest(pairing.homeId()), earliest(pairing.awayId()));
        }

        private int earliest(String team) {
            Integer last = lastPlayed.get(team);
            if (last == null) {
                return 0;
            }
            return last + GAP;
        }

        private void mark(Pairing pairing, int day) {
            lastPlayed.put(pairing.homeId(), day);
            lastPlayed.put(pairing.awayId(), day);
            gamesOnDay.merge(day, 1, Integer::sum);
            Set<String> teams = teamsOnDay.computeIfAbsent(day, ignored -> new HashSet<>());
            teams.add(pairing.homeId());
            teams.add(pairing.awayId());
        }

        private static boolean done(boolean[] placed) {
            for (boolean value : placed) {
                if (!value) {
                    return false;
                }
            }
            return true;
        }

        private static int countPlaced(boolean[] placed) {
            int count = 0;
            for (boolean value : placed) {
                if (value) {
                    count++;
                }
            }
            return count;
        }
    }
}
