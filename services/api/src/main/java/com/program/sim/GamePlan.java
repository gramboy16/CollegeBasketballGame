package com.program.sim;

public record GamePlan(int pace, int shotDiet, Defense defense) {

    public GamePlan {
        if (pace < 1 || pace > 10 || shotDiet < 1 || shotDiet > 10) {
            throw new IllegalArgumentException("pace and shot diet are 1 to 10");
        }
        if (defense == null) {
            throw new IllegalArgumentException("defense");
        }
    }

    public static GamePlan balanced() {
        return new GamePlan(5, 5, Defense.DROP);
    }
}
