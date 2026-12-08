package com.program.stats;

public record RosterSeason(
        int games,
        int minutesPlayed,
        int points,
        int rebounds,
        int assists,
        int steals,
        int blocks,
        int fieldGoalsMade,
        int fieldGoalsAttempted,
        int threesMade,
        int threesAttempted,
        int freeThrowsMade,
        int freeThrowsAttempted
) {
    public static final RosterSeason NONE = new RosterSeason(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
}
