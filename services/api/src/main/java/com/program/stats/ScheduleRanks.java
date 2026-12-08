package com.program.stats;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A stand-in for the AP poll. The top ten teams by counting-game record are ranked.
 * A team that has not played a counting game is unranked.
 */
public final class ScheduleRanks {

    public static final int LIMIT = 10;

    public record Record(UUID id, String name, int wins, int losses) {
    }

    private ScheduleRanks() {
    }

    public static Map<UUID, Integer> of(List<Record> teams) {
        List<Record> ranked = teams.stream()
                .filter(team -> team.wins() + team.losses() > 0)
                .sorted(Comparator.comparingInt(Record::wins).reversed()
                        .thenComparingInt(Record::losses)
                        .thenComparing(Record::name)
                        .thenComparing(Record::id))
                .limit(LIMIT)
                .toList();
        Map<UUID, Integer> ranks = new LinkedHashMap<>();
        for (int place = 0; place < ranked.size(); place++) {
            ranks.put(ranked.get(place).id(), place + 1);
        }
        return ranks;
    }
}
