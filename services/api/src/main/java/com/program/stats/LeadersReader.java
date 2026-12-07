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

    private static final Set<String> STATS = Set.of("pts", "reb", "ast");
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
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_stat", "Leaders are points, rebounds, or assists.");
        }
        Map<UUID, Total> totals = new LinkedHashMap<>();
        for (PlayerGameStatsEntity line : stats.findCountingLines(careerId)) {
            PlayerEntity player = line.player;
            Total total = totals.computeIfAbsent(
                    player.id,
                    id -> new Total(id, player.name, teamName(player))
            );
            total.sum += value(line, stat);
        }
        List<Total> ranked = new ArrayList<>(totals.values());
        ranked.sort(Comparator.comparingInt(Total::sum).reversed()
                .thenComparing((Total total) -> total.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(total -> total.id));
        return ranked.stream()
                .limit(LIMIT)
                .map(total -> new Leader(total.id, total.name, total.teamName, total.sum))
                .toList();
    }

    private static int value(PlayerGameStatsEntity line, String stat) {
        return switch (stat) {
            case "pts" -> line.points;
            case "reb" -> line.rebounds;
            case "ast" -> line.assists;
            default -> throw new IllegalStateException(stat);
        };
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
        private int sum;

        private Total(UUID id, String name, String teamName) {
            this.id = id;
            this.name = name;
            this.teamName = teamName;
        }

        private int sum() {
            return sum;
        }
    }
}
