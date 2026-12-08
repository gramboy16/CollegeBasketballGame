package com.program.game;

import com.program.season.SeasonEntity;
import com.program.sim.Balance;
import com.program.sim.BoxLine;
import com.program.sim.GameResult;
import com.program.sim.SimTeam;
import com.program.team.PairMinutesHandler;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PairMinutesRecord {

    private final PairMinutesHandler pairMinutesHandler;

    public PairMinutesRecord(PairMinutesHandler pairMinutesHandler) {
        this.pairMinutesHandler = pairMinutesHandler;
    }

    public void record(SeasonEntity season, GameResult result, SimTeam home, SimTeam away) {
        credit(season, home, result.homeTogether(), result.boxScore());
        credit(season, away, result.awayTogether(), result.boxScore());
    }

    /** Planned overlap for a 40-minute game. A player who did not play is left out. */
    public static int expectedOverlap(int left, int right) {
        if (left <= 0 || right <= 0) {
            return 0;
        }
        return (int) Math.round(left * (double) right / (Balance.GAME_SECONDS / 60.0));
    }

    private void credit(SeasonEntity season, SimTeam team, Map<String, Integer> together, List<BoxLine> box) {
        if (team.floorPlan() != null) {
            for (Map.Entry<String, Integer> entry : together.entrySet()) {
                String[] parts = entry.getKey().split("\\|", -1);
                if (parts.length != 2) {
                    continue;
                }
                UUID left = parse(parts[0]);
                UUID right = parse(parts[1]);
                if (left == null || right == null) {
                    continue;
                }
                pairMinutesHandler.add(season, left, right, (int) Math.round(entry.getValue() / 60.0));
            }
            return;
        }
        List<BoxLine> lines = new ArrayList<>();
        for (BoxLine line : box) {
            if (team.id().equals(line.teamId()) && line.minutes() > 0) {
                lines.add(line);
            }
        }
        for (int i = 0; i < lines.size(); i++) {
            for (int j = i + 1; j < lines.size(); j++) {
                UUID left = parse(lines.get(i).playerId());
                UUID right = parse(lines.get(j).playerId());
                if (left == null || right == null) {
                    continue;
                }
                pairMinutesHandler.add(season, left, right, expectedOverlap(lines.get(i).minutes(), lines.get(j).minutes()));
            }
        }
    }

    private static UUID parse(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
