package com.program.sim;

public record SimPlayer(
        String id,
        String name,
        String teamId,
        Position position,
        Ratings ratings,
        int minutes,
        int years
) {

    /** One year in the program: a freshman, or a player who just arrived. */
    public SimPlayer(String id, String name, String teamId, Position position, Ratings ratings, int minutes) {
        this(id, name, teamId, position, ratings, minutes, 1);
    }
}
