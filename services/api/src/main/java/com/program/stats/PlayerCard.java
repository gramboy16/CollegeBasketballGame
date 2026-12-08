package com.program.stats;

import java.util.List;
import java.util.UUID;

public record PlayerCard(
        UUID id,
        String name,
        String position,
        String classYear,
        UUID teamId,
        String teamName,
        int height,
        int weight,
        int wingspan,
        String hometown,
        String state,
        Integer recruitingRank,
        int stars,
        int overall,
        PlayerRatings ratings,
        List<PlayerSeason> years,
        List<PlayerTendency> tendencies,
        List<String> awards
) {
}
