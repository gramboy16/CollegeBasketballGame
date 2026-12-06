package com.program.game;

import java.util.List;
import java.util.UUID;

public record LastResult(
        UUID gameId,
        String homeTeam,
        String awayTeam,
        int homeScore,
        int awayScore,
        boolean countsInStandings,
        boolean userHome,
        List<String> highlights,
        List<BoxTeam> teams
) {
}
