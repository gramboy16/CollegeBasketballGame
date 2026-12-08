package com.program.team;

import com.program.stats.RosterSeason;

import java.util.UUID;

public record RosterPlayer(
        UUID id,
        String name,
        String position,
        String classYear,
        int overall,
        int finishing,
        int midrange,
        int three,
        int playmaking,
        int handle,
        int rebound,
        int perimeterDefense,
        int interiorDefense,
        int stamina,
        int iq,
        int potential,
        int minutes,
        int morale,
        String origin,
        String hometown,
        String state,
        int height,
        int weight,
        int wingspan,
        Integer recruitingRank,
        RosterSeason season,
        String chartPosition,
        Integer chartString
) {
}
