package com.program.team;

import java.util.List;
import java.util.UUID;

public record Roster(
        UUID careerId,
        long version,
        String teamName,
        int minutesAssigned,
        int minutesRequired,
        List<RosterPlayer> players,
        List<SharedMinutesRow> pairs
) {
}
