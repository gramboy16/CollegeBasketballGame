package com.program.team;

import com.program.sim.Defense;
import com.program.sim.Pace;
import com.program.sim.ShotProfile;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GamePlanRequest(
        @NotNull @Min(0) Long version,
        @NotNull Pace pace,
        @NotNull ShotProfile shotProfile,
        @NotNull Defense defense
) {
}
