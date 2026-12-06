package com.program.sim;

import java.util.List;

public record SimTeam(
        String id,
        String name,
        List<SimPlayer> players,
        GamePlan plan,
        boolean tactician
) {

    public SimTeam {
        players = List.copyOf(players);
    }
}
