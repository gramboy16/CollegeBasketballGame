package com.program.team;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record RotationMatrixRequest(
        @NotNull Long version,
        @NotNull @Size(min = 20, max = 20) List<@NotNull List<@NotNull UUID>> regulation,
        @NotNull List<@NotNull UUID> overtime,
        @NotNull List<@NotNull UUID> garbage
) {
}
