package com.program.stats;

import java.util.UUID;

public record FinalGame(
        UUID id,
        int dayIndex,
        String homeName,
        String awayName,
        int homeScore,
        int awayScore,
        boolean userCoached,
        boolean countsInStandings
) {
}
