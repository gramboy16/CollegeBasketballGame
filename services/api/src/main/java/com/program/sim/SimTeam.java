package com.program.sim;

import java.util.List;

public record SimTeam(
        String id,
        String name,
        List<SimPlayer> players,
        GamePlan plan,
        boolean tactician,
        FloorPlan floorPlan,
        SharedMinutes sharedMinutes
) {

    public SimTeam {
        players = List.copyOf(players);
        if (sharedMinutes == null) {
            sharedMinutes = SharedMinutes.none();
        }
    }

    public SimTeam(String id, String name, List<SimPlayer> players, GamePlan plan, boolean tactician, FloorPlan floorPlan) {
        this(id, name, players, plan, tactician, floorPlan, SharedMinutes.none());
    }
}
