package com.program.team;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record RotationRequest(
        @NotNull @Min(0) Long version,
        @NotNull @Size(min = 1) List<@Valid Assignment> players
) {
    public record Assignment(
            @NotNull UUID playerId,
            @NotNull @Min(0) @Max(40) Integer minutes
    ) {
    }
}
