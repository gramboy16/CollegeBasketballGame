package com.program.stats;

import java.util.UUID;

public record ScheduleGame(
        UUID id,
        int dayIndex,
        String homeName,
        String awayName,
        String homeConference,
        String awayConference,
        Integer homeScore,
        Integer awayScore,
        boolean userCoached,
        boolean countsInStandings,
        Integer homeRank,
        Integer awayRank
) {
}
