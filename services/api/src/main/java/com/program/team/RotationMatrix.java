package com.program.team;

import java.util.List;
import java.util.UUID;

public record RotationMatrix(
        UUID careerId,
        long version,
        int segmentMinutes,
        List<List<UUID>> regulation,
        List<UUID> overtime,
        List<UUID> garbage
) {
}
