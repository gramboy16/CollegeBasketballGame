package com.program.sim;

public record SimPlayer(
        String id,
        String name,
        String teamId,
        Position position,
        Ratings ratings,
        int minutes
) {
}
