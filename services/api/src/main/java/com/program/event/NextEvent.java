package com.program.event;

public record NextEvent(
        String kind,
        int dayIndex,
        String summary,
        boolean continueBlocked,
        String blockReason
) {
}
