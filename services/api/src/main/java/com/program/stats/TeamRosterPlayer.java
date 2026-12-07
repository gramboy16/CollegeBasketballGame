package com.program.stats;

import java.util.UUID;

public record TeamRosterPlayer(
        UUID id,
        String name,
        String position,
        String classYear,
        int overall,
        String hometown,
        int minutes
) {
}
