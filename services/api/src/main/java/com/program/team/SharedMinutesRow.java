package com.program.team;

import java.util.UUID;

public record SharedMinutesRow(UUID playerLow, UUID playerHigh, int minutes) {
}
