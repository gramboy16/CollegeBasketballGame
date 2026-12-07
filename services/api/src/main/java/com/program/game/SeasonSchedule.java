package com.program.game;

import java.util.ArrayList;
import java.util.List;

/**
 * Full season pairings for ten Lakes teams and eight non-conference opponents.
 * Night 0 is day 0. Leaving night i adds 3 when i is even and 4 when i is odd.
 */
public final class SeasonSchedule {

    private static final int LAKES = 10;
    private static final int OPPONENTS = 8;

    private SeasonSchedule() {
    }

    public static Result schedule(List<String> lakes, List<String> opponents, String userTeamId) {
        if (lakes.size() != LAKES || opponents.size() != OPPONENTS) {
            throw new IllegalArgumentException("A season needs 10 conference teams and 8 opponents.");
        }
        List<Game> games = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        int night = 0;
        night = addNight(games, events, night, exhibition(lakes), userTeamId);
        for (int round = 0; round < LAKES; round++) {
            night = addNight(games, events, night, nonConference(lakes, opponents, round), userTeamId);
        }
        List<Pairing> conference = conference(lakes);
        int gamesPerNight = LAKES / 2;
        for (int round = 0; round < (LAKES - 1) * 2; round++) {
            int from = round * gamesPerNight;
            night = addNight(games, events, night, conference.subList(from, from + gamesPerNight), userTeamId);
        }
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

    private static int addNight(
            List<Game> games,
            List<Event> events,
            int night,
            List<Pairing> pairings,
            String userTeamId
    ) {
        int day = dayIndex(night);
        Integer userGame = null;
        boolean others = false;
        for (Pairing pairing : pairings) {
            boolean userCoached = pairing.homeId().equals(userTeamId) || pairing.awayId().equals(userTeamId);
            int index = games.size();
            games.add(new Game(pairing.homeId(), pairing.awayId(), pairing.countsInStandings(), userCoached, day));
            if (userCoached && userGame == null) {
                userGame = index;
            } else if (!userCoached) {
                others = true;
            }
        }
        if (userGame != null) {
            events.add(new Event(events.size(), "PREP", userGame, day));
            events.add(new Event(events.size(), "GAME", userGame, day));
        }
        if (others || userGame == null) {
            events.add(new Event(events.size(), "SLATE", null, day));
        }
        return night + 1;
    }

    private static int dayIndex(int night) {
        int day = 0;
        for (int left = 0; left < night; left++) {
            day += left % 2 == 0 ? 3 : 4;
        }
        return day;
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
}
