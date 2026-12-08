package com.program.stats;

import java.util.UUID;

public record Leader(
        UUID id,
        String name,
        String teamName,
        int games,
        double minutesPerGame,
        double pointsPerGame,
        double reboundsPerGame,
        double assistsPerGame,
        double stealsPerGame,
        double blocksPerGame,
        double turnoversPerGame,
        double threesPerGame,
        int fieldGoalsMade,
        int fieldGoalsAttempted,
        int threesMade,
        int threesAttempted,
        int freeThrowsMade,
        int freeThrowsAttempted
) {
}
