package com.program.sim;

import java.util.List;

public record GameResult(
        int homeScore,
        int awayScore,
        List<BoxLine> boxScore,
        List<String> highlights,
        long seed
) {

    public GameResult {
        boxScore = List.copyOf(boxScore);
        highlights = List.copyOf(highlights);
    }
}
