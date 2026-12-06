package com.program.team;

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
        String origin
) {
}
