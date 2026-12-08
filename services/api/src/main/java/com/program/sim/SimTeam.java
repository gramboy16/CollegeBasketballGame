package com.program.sim;

import java.util.List;

public record SimTeam(
        String id,
        String name,
        List<SimPlayer> players,
        GamePlan plan,
        boolean tactician,
        FloorPlan floorPlan
) {

    public SimTeam {
        players = List.copyOf(players);
    }
}
