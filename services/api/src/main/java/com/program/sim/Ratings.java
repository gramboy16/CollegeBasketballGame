package com.program.sim;

/**
 * Overall is derived. It is not stored.
 */
public record Ratings(
        int finishing,
        int midrange,
        int three,
        int playmaking,
        int handle,
        int rebound,
        int perimeterDefense,
        int interiorDefense,
        int stamina,
        int iq,
        int potential
) {

    public int overall() {
        int sum = finishing + midrange + three + playmaking + handle
                + rebound + perimeterDefense + interiorDefense + stamina + iq;
        return Math.round(sum / 10.0f);
    }
}
