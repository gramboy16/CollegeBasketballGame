package com.program.sim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectivenessTest {

    @Test
    void thresholdFollowsThePlan() {
        assertEquals(30, Effectiveness.threshold(50));
        assertEquals(36, Effectiveness.threshold(80));
    }

    @Test
    void factorReachesTheFloorEightMinutesOver() {
        assertEquals(1.0, Effectiveness.factor(50, 30));
        assertEquals(0.925, Effectiveness.factor(50, 34), 1e-9);
        assertEquals(Balance.STAMINA_FLOOR, Effectiveness.factor(50, 38), 1e-9);
        assertEquals(Balance.STAMINA_FLOOR, Effectiveness.factor(50, 48), 1e-9);
    }
}
