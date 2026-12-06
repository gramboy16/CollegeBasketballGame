package com.program.sim;

public record BoxLine(
        String playerId,
        String playerName,
        String teamId,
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

    public int pointsFromShots() {
        return 2 * (fieldGoalsMade - threesMade) + 3 * threesMade + freeThrowsMade;
    }
}
