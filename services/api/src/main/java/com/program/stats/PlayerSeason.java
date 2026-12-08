package com.program.stats;

public record PlayerSeason(
        int year,
        int games,
        int minutes,
        int points,
        int rebounds,
        int assists,
        int steals,
        int blocks,
        int turnovers,
        int fieldGoalsMade,
        int fieldGoalsAttempted,
        int threesMade,
        int threesAttempted,
        int freeThrowsMade,
        int freeThrowsAttempted
) {
}
