package com.program.player;

import java.util.List;

/**
 * Cities grouped under a state. The state carries the talent weight.
 * A draw picks a state first, then a city, so a longer city list does not make a state more common.
 */
public record Places(List<State> states) {

    public Places {
        states = List.copyOf(states);
    }

    public int heaviestWeight() {
        int heaviest = 0;
        for (State state : states) {
            heaviest = Math.max(heaviest, state.weight());
        }
        return heaviest;
    }

    public int weightOf(String code) {
        for (State state : states) {
            if (state.code().equals(code)) {
                return state.weight();
            }
        }
        throw new IllegalArgumentException("unknown state");
    }

    public boolean contains(String code, String city) {
        for (State state : states) {
            if (!state.code().equals(code)) {
                continue;
            }
            for (City place : state.cities()) {
                if (place.name().equals(city)) {
                    return true;
                }
            }
        }
        return false;
    }

    public record State(String code, int weight, List<City> cities) {

        public State {
            cities = List.copyOf(cities);
        }
    }

    public record City(String name, int weight) {
    }
}
