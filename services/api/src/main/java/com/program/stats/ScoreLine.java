package com.program.stats;

import java.util.UUID;

public record ScoreLine(
        UUID id,
        String name,
        int minutes,
        int points,
        int rebounds,
        int assists,
        int steals,
        int blocks,
        int turnovers,
        int fgm,
        int fga,
        int tpm,
        int tpa,
        int ftm,
        int fta
) {
}
