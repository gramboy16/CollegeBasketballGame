package com.program.stats;

import java.util.List;
import java.util.UUID;

public record TeamRoster(
        UUID id,
        String name,
        boolean userControlled,
        List<TeamRosterPlayer> players
) {
}
