package com.program.career;

import com.program.coach.Focus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCareerRequest(
        @NotBlank @Size(max = 40) String coachName,
        @NotNull Focus focus,
        @NotBlank @Size(max = 40) @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*") String programId
) {
}
