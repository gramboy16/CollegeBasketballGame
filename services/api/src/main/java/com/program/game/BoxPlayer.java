package com.program.game;

public record BoxPlayer(
        String playerId,
        String name,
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
