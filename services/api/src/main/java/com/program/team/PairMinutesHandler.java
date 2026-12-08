package com.program.team;

import com.program.season.SeasonEntity;
import com.program.sim.SharedMinutes;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PairMinutesHandler {

    private final PairMinutesRepository pairs;
    private final EntityManager em;

    public PairMinutesHandler(PairMinutesRepository pairs, EntityManager em) {
        this.pairs = pairs;
        this.em = em;
    }

    public Map<String, Integer> among(UUID seasonId, Collection<UUID> playerIds) {
        Map<String, Integer> shared = new HashMap<>();
        for (PairMinutesEntity row : rows(seasonId, playerIds)) {
            shared.put(SharedMinutes.key(row.playerLow.toString(), row.playerHigh.toString()), row.minutes);
        }
        return shared;
    }

    public List<SharedMinutesRow> shared(UUID seasonId, Collection<UUID> playerIds) {
        return rows(seasonId, playerIds).stream()
                .map(row -> new SharedMinutesRow(row.playerLow, row.playerHigh, row.minutes))
                .toList();
    }

    public void add(SeasonEntity season, UUID first, UUID second, int minutes) {
        if (minutes <= 0 || first.equals(second)) {
            return;
        }
        // Postgres orders uuid values by their canonical bytes, which matches the string form.
        // UUID.compareTo does not, so the pair_minutes_order check would reject it.
        boolean firstLower = first.toString().compareTo(second.toString()) <= 0;
        UUID low = firstLower ? first : second;
        UUID high = firstLower ? second : first;
        var existing = pairs.findBySeason_IdAndPlayerLowAndPlayerHigh(season.id, low, high);
        if (existing.isPresent()) {
            existing.get().minutes += minutes;
            return;
        }
        PairMinutesEntity row = new PairMinutesEntity();
        row.id = UUID.randomUUID();
        row.season = season;
        row.playerLow = low;
        row.playerHigh = high;
        row.minutes = minutes;
        em.persist(row);
    }

    /**
     * Credits games already played from the minutes stored on those box scores.
     * A second run finds the table occupied and leaves it alone.
     */
    @Transactional
    public void backfillIfEmpty() {
        if (pairs.count() > 0) {
            return;
        }
        @SuppressWarnings("unchecked")
        List<Object[]> found = em.createNativeQuery("""
                SELECT g.season_id,
                       a.player_id,
                       b.player_id,
                       SUM(CAST(ROUND(a.minutes::numeric * b.minutes::numeric / 40) AS integer))
                FROM player_game_stats a
                JOIN player_game_stats b
                  ON b.game_id = a.game_id
                 AND a.player_id < b.player_id
                JOIN games g ON g.id = a.game_id
                JOIN players pa ON pa.id = a.player_id
                JOIN players pb ON pb.id = b.player_id
                WHERE a.minutes > 0
                  AND b.minutes > 0
                  AND (
                      (pa.team_id = g.home_team_id AND pb.team_id = g.home_team_id)
                      OR (pa.team_id = g.away_team_id AND pb.team_id = g.away_team_id)
                  )
                GROUP BY g.season_id, a.player_id, b.player_id
                HAVING SUM(CAST(ROUND(a.minutes::numeric * b.minutes::numeric / 40) AS integer)) > 0
                """).getResultList();
        for (Object[] row : found) {
            SeasonEntity season = em.getReference(SeasonEntity.class, uuid(row[0]));
            add(season, uuid(row[1]), uuid(row[2]), number(row[3]));
        }
    }

    private List<PairMinutesEntity> rows(UUID seasonId, Collection<UUID> playerIds) {
        if (playerIds.isEmpty()) {
            return List.of();
        }
        return pairs.findAmong(seasonId, playerIds);
    }

    private static UUID uuid(Object value) {
        if (value instanceof UUID id) {
            return id;
        }
        return UUID.fromString(value.toString());
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }
}
