package com.program.stats;

import com.program.career.CareerEntity;
import com.program.game.PlayerGameStatsEntity;
import com.program.game.PlayerGameStatsRepository;
import com.program.season.SeasonEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RosterSeasonReader {

    private final PlayerGameStatsRepository stats;

    public RosterSeasonReader(PlayerGameStatsRepository stats) {
        this.stats = stats;
    }

    @Transactional(readOnly = true)
    public Map<UUID, RosterSeason> read(CareerEntity career) {
        return totals(career.currentSeason, stats.findCountingLines(career.id));
    }

    static Map<UUID, RosterSeason> totals(SeasonEntity current, List<PlayerGameStatsEntity> lines) {
        Map<UUID, Totals> byPlayer = new LinkedHashMap<>();
        for (PlayerGameStatsEntity line : lines) {
            if (!current.id.equals(line.game.season.id)) {
                continue;
            }
            byPlayer.computeIfAbsent(line.player.id, id -> new Totals()).add(line);
        }
        Map<UUID, RosterSeason> seasons = new LinkedHashMap<>();
        for (Map.Entry<UUID, Totals> entry : byPlayer.entrySet()) {
            seasons.put(entry.getKey(), entry.getValue().season());
        }
        return seasons;
    }

    private static final class Totals {
        private int games;
        private int minutesPlayed;
        private int points;
        private int rebounds;
        private int assists;
        private int steals;
        private int blocks;
        private int fieldGoalsMade;
        private int fieldGoalsAttempted;
        private int threesMade;
        private int threesAttempted;
        private int freeThrowsMade;
        private int freeThrowsAttempted;

        private void add(PlayerGameStatsEntity line) {
            games++;
            minutesPlayed += line.minutes;
            points += line.points;
            rebounds += line.rebounds;
            assists += line.assists;
            steals += line.steals;
            blocks += line.blocks;
            fieldGoalsMade += line.fgm;
            fieldGoalsAttempted += line.fga;
            threesMade += line.tpm;
            threesAttempted += line.tpa;
            freeThrowsMade += line.ftm;
            freeThrowsAttempted += line.fta;
        }

        private RosterSeason season() {
            return new RosterSeason(
                    games,
                    minutesPlayed,
                    points,
                    rebounds,
                    assists,
                    steals,
                    blocks,
                    fieldGoalsMade,
                    fieldGoalsAttempted,
                    threesMade,
                    threesAttempted,
                    freeThrowsMade,
                    freeThrowsAttempted
            );
        }
    }
}
