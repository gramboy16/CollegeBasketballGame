package com.program.stats;

import java.util.List;
import java.util.UUID;

public record GameBox(
        UUID id,
        int dayIndex,
        boolean userCoached,
        boolean countsInStandings,
        List<String> highlights,
        ScoreSide home,
        ScoreSide away
) {
}
