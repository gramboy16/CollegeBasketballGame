package com.program.team;

import com.program.sim.Defense;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GamePlanRequest(
        @NotNull @Min(0) Long version,
        @NotNull @Min(1) @Max(10) Integer pace,
        @NotNull @Min(1) @Max(10) Integer shotDiet,
        @NotNull Defense defense
) {
}
