package com.program.stats;

import com.program.career.CareerHandler;
import com.program.game.PlayerGameStatsEntity;
import com.program.game.PlayerGameStatsRepository;
import com.program.player.PlayerEntity;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LeadersReader {

    private static final Set<String> STATS = Set.of("pts", "reb", "ast", "stl", "blk", "tpm");
    private static final int LIMIT = 10;

    private final CareerHandler careers;
    private final PlayerGameStatsRepository stats;

    public LeadersReader(CareerHandler careers, PlayerGameStatsRepository stats) {
        this.careers = careers;
        this.stats = stats;
    }

    @Transactional(readOnly = true)
    public List<Leader> leaders(String sub, UUID careerId, String stat) {
        careers.requireOwned(sub, careerId);
        if (stat == null || !STATS.contains(stat)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_stat", "Leaders are points, rebounds, assists, steals, blocks, or threes.");
        }
        Map<UUID, Total> totals = new LinkedHashMap<>();
        for (PlayerGameStatsEntity line : stats.findCountingLines(careerId)) {
            if (line.minutes <= 0) {
                continue;
            }
            PlayerEntity player = line.player;
            Total total = totals.computeIfAbsent(
                    player.id,
                    id -> new Total(id, player.name, teamName(player))
            );
            total.add(line);
        }
        List<Total> ranked = new ArrayList<>(totals.values());
        ranked.sort(Comparator.comparingDouble((Total total) -> total.perGame(stat)).reversed()
                .thenComparing((Total total) -> total.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(total -> total.id));
        return ranked.stream().limit(LIMIT).map(Total::leader).toList();
    }

    private static String teamName(PlayerEntity player) {
        if (player.team == null) {
            return "";
        }
        return player.team.name;
    }

    private static final class Total {
        private final UUID id;
        private final String name;
        private final String teamName;
        private int games;
        private int minutes;
        private int points;
        private int rebounds;
        private int assists;
        private int steals;
        private int blocks;
        private int turnovers;
        private int threes;
        private int fieldGoalsMade;
        private int fieldGoalsAttempted;
        private int threesAttempted;
        private int freeThrowsMade;
        private int freeThrowsAttempted;

        private Total(UUID id, String name, String teamName) {
            this.id = id;
            this.name = name;
            this.teamName = teamName;
        }

        private void add(PlayerGameStatsEntity line) {
            games++;
            minutes += line.minutes;
            points += line.points;
            rebounds += line.rebounds;
            assists += line.assists;
            steals += line.steals;
            blocks += line.blocks;
            turnovers += line.turnovers;
            threes += line.tpm;
            fieldGoalsMade += line.fgm;
            fieldGoalsAttempted += line.fga;
            threesAttempted += line.tpa;
            freeThrowsMade += line.ftm;
            freeThrowsAttempted += line.fta;
        }

        private double perGame(String stat) {
            int total = switch (stat) {
                case "pts" -> points;
                case "reb" -> rebounds;
                case "ast" -> assists;
                case "stl" -> steals;
                case "blk" -> blocks;
                case "tpm" -> threes;
                default -> throw new IllegalStateException(stat);
            };
            return (double) total / games;
        }

        private Leader leader() {
            return new Leader(
                    id,
                    name,
                    teamName,
                    games,
                    per(minutes),
                    per(points),
                    per(rebounds),
                    per(assists),
                    per(steals),
                    per(blocks),
                    per(turnovers),
                    per(threes),
                    fieldGoalsMade,
                    fieldGoalsAttempted,
                    threes,
                    threesAttempted,
                    freeThrowsMade,
                    freeThrowsAttempted
            );
        }

        private double per(int total) {
            return (double) total / games;
        }
    }
}
