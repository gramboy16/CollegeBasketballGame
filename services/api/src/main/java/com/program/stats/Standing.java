package com.program.stats;

import java.util.UUID;

public record Standing(
        UUID id,
        String name,
        int conferenceWins,
        int conferenceLosses,
        int overallWins,
        int overallLosses
) {
}
