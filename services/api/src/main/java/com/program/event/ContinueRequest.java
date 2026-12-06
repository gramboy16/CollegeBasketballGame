package com.program.event;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ContinueRequest(@NotNull @Min(0) Long version) {
}
