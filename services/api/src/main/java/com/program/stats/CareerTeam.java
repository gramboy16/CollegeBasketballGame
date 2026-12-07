package com.program.stats;

import java.util.UUID;

public record CareerTeam(
        UUID id,
        String name,
        String conferenceName,
        int prestige,
        boolean userControlled
) {
}
