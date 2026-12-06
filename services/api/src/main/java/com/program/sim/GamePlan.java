package com.program.sim;

public record GamePlan(Pace pace, ShotProfile shotProfile, Defense defense) {

    public static GamePlan balanced() {
        return new GamePlan(Pace.NEUTRAL, ShotProfile.BALANCED, Defense.DROP);
    }
}
