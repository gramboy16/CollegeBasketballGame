package com.program.career;

import com.program.event.NextEvent;
import com.program.game.LastResult;
import com.program.team.GamePlanView;

import java.util.UUID;

public record Office(
        UUID id,
        long version,
        String coachName,
        String focus,
        int reputation,
        String teamName,
        int prestige,
        String conference,
        int wins,
        int losses,
        int jobSecurity,
        int seasonYear,
        String phase,
        GamePlanView gamePlan,
        NextEvent nextEvent,
        LastResult lastResult
) {
}
