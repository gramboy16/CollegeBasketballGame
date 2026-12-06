package com.program.sim;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class HighlightPicker {

    record ScoringEvent(
            int clockRemaining,
            String teamId,
            String teamName,
            String playerId,
            String playerName,
            int points,
            int homeScore,
            int awayScore
    ) {
    }

    private record Candidate(int clockRemaining, int priority, int size, String text) {
    }

    private HighlightPicker() {
    }

    static List<String> choose(List<ScoringEvent> events, String homeName, String awayName) {
        List<Candidate> candidates = new ArrayList<>();
        addRuns(events, candidates);
        addBursts(events, candidates);
        addLeadChanges(events, homeName, awayName, candidates);

        candidates.sort(Comparator.comparingInt(Candidate::priority).reversed()
                .thenComparing(Comparator.comparingInt(Candidate::size).reversed())
                .thenComparing(Comparator.comparingInt(Candidate::clockRemaining).reversed()));
        if (candidates.size() > Balance.HIGHLIGHT_LIMIT) {
            candidates = new ArrayList<>(candidates.subList(0, Balance.HIGHLIGHT_LIMIT));
        }
        candidates.sort(Comparator.comparingInt(Candidate::clockRemaining).reversed());
        return candidates.stream().map(Candidate::text).toList();
    }

    private static void addRuns(List<ScoringEvent> events, List<Candidate> candidates) {
        String runTeam = null;
        String runName = null;
        int runPoints = 0;
        int runClock = 0;
        for (ScoringEvent event : events) {
            if (event.teamId().equals(runTeam)) {
                runPoints += event.points();
                runClock = event.clockRemaining();
            } else {
                closeRun(candidates, runName, runPoints, runClock);
                runTeam = event.teamId();
                runName = event.teamName();
                runPoints = event.points();
                runClock = event.clockRemaining();
            }
        }
        closeRun(candidates, runName, runPoints, runClock);
    }

    private static void closeRun(List<Candidate> candidates, String teamName, int points, int clock) {
        if (teamName != null && points >= Balance.RUN_POINTS) {
            candidates.add(new Candidate(
                    clock,
                    2,
                    points,
                    teamName + " rips off a " + points + "-0 run."
            ));
        }
    }

    private static void addBursts(List<ScoringEvent> events, List<Candidate> candidates) {
        Map<String, List<ScoringEvent>> byPlayer = new LinkedHashMap<>();
        for (ScoringEvent event : events) {
            byPlayer.computeIfAbsent(event.playerId(), ignored -> new ArrayList<>()).add(event);
        }
        for (List<ScoringEvent> plays : byPlayer.values()) {
            int best = 0;
            ScoringEvent bestEnd = null;
            for (int i = 0; i < plays.size(); i++) {
                ScoringEvent end = plays.get(i);
                int sum = 0;
                for (int j = 0; j <= i; j++) {
                    ScoringEvent earlier = plays.get(j);
                    if (earlier.clockRemaining() - end.clockRemaining() <= Balance.BURST_WINDOW_SECONDS) {
                        sum += earlier.points();
                    }
                }
                if (sum > best) {
                    best = sum;
                    bestEnd = end;
                }
            }
            if (best >= Balance.BURST_POINTS && bestEnd != null) {
                candidates.add(new Candidate(
                        bestEnd.clockRemaining(),
                        1,
                        best,
                        bestEnd.playerName() + " scores " + best + " points in a short span."
                ));
            }
        }
    }

    private static void addLeadChanges(
            List<ScoringEvent> events,
            String homeName,
            String awayName,
            List<Candidate> candidates
    ) {
        int previousHome = 0;
        int previousAway = 0;
        for (ScoringEvent event : events) {
            if (event.clockRemaining() <= Balance.LAST_MINUTE_SECONDS) {
                String before = leader(previousHome, previousAway, homeName, awayName);
                String after = leader(event.homeScore(), event.awayScore(), homeName, awayName);
                if (after != null && !after.equals(before)) {
                    candidates.add(new Candidate(
                            event.clockRemaining(),
                            3,
                            1,
                            after + " takes the lead with " + clock(event.clockRemaining()) + " left."
                    ));
                }
            }
            previousHome = event.homeScore();
            previousAway = event.awayScore();
        }
    }

    private static String leader(int home, int away, String homeName, String awayName) {
        if (home > away) {
            return homeName;
        }
        if (away > home) {
            return awayName;
        }
        return null;
    }

    private static String clock(int secondsRemaining) {
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;
        return minutes + ":" + (seconds < 10 ? "0" + seconds : seconds);
    }
}
