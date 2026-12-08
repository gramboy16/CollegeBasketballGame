package com.program.sim;

import java.util.List;
import java.util.Map;

public record GameResult(
        int homeScore,
        int awayScore,
        List<BoxLine> boxScore,
        List<String> highlights,
        long seed,
        Map<String, Integer> homeTogether,
        Map<String, Integer> awayTogether
) {

    public GameResult {
        boxScore = List.copyOf(boxScore);
        highlights = List.copyOf(highlights);
        homeTogether = Map.copyOf(homeTogether);
        awayTogether = Map.copyOf(awayTogether);
    }
}
