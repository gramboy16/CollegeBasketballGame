package com.program.event;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SimRequest(@NotNull @Min(0) Long version, @NotNull SimSpan span) {
}
