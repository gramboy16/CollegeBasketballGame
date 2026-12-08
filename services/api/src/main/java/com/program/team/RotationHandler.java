package com.program.team;

import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.sim.FloorPlan;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RotationHandler {

    private final RotationLineupRepository lineups;
    private final EntityManager em;
    private final PlayerHandler playerHandler;

    public RotationHandler(RotationLineupRepository lineups, EntityManager em, PlayerHandler playerHandler) {
        this.lineups = lineups;
        this.em = em;
        this.playerHandler = playerHandler;
    }

    @Transactional
    public FloorPlan ensure(TeamEntity team, List<PlayerEntity> roster) {
        List<RotationLineupEntity> rows = lineups.findByTeam_IdOrderByKindAscSegmentAsc(team.id);
        if (rows.size() == FloorPlan.SEGMENTS + 2) {
            return toPlan(rows);
        }
        clear(rows);
        FloorPlan plan = FloorPlan.fromMinutes(ids(roster), minutes(roster));
        write(team, plan);
        applyMinutes(roster, plan);
        return plan;
    }

    @Transactional
    public void replace(TeamEntity team, List<PlayerEntity> roster, FloorPlan plan) {
        clear(lineups.findByTeam_IdOrderByKindAscSegmentAsc(team.id));
        write(team, plan);
        applyMinutes(roster, plan);
    }

    private void clear(List<RotationLineupEntity> rows) {
        for (RotationLineupEntity row : rows) {
            em.remove(row);
        }
        if (!rows.isEmpty()) {
            em.flush();
        }
    }

    private void write(TeamEntity team, FloorPlan plan) {
        for (int segment = 0; segment < plan.regulation().size(); segment++) {
            em.persist(row(team, "REGULATION", segment, plan.regulation().get(segment)));
        }
        em.persist(row(team, "OVERTIME", 0, plan.overtime()));
        em.persist(row(team, "GARBAGE", 0, plan.garbage()));
    }

    private RotationLineupEntity row(TeamEntity team, String kind, int segment, List<String> players) {
        RotationLineupEntity row = new RotationLineupEntity();
        row.id = UUID.randomUUID();
        row.team = team;
        row.kind = kind;
        row.segment = segment;
        row.player1 = UUID.fromString(players.get(0));
        row.player2 = UUID.fromString(players.get(1));
        row.player3 = UUID.fromString(players.get(2));
        row.player4 = UUID.fromString(players.get(3));
        row.player5 = UUID.fromString(players.get(4));
        return row;
    }

    private FloorPlan toPlan(List<RotationLineupEntity> rows) {
        List<List<String>> regulation = new ArrayList<>();
        for (int segment = 0; segment < FloorPlan.SEGMENTS; segment++) {
            regulation.add(null);
        }
        List<String> overtime = null;
        List<String> garbage = null;
        for (RotationLineupEntity row : rows) {
            List<String> lineup = List.of(
                    row.player1.toString(),
                    row.player2.toString(),
                    row.player3.toString(),
                    row.player4.toString(),
                    row.player5.toString()
            );
            switch (row.kind) {
                case "REGULATION" -> regulation.set(row.segment, lineup);
                case "OVERTIME" -> overtime = lineup;
                case "GARBAGE" -> garbage = lineup;
                default -> throw new IllegalStateException(row.kind);
            }
        }
        return new FloorPlan(regulation, overtime, garbage);
    }

    private void applyMinutes(List<PlayerEntity> roster, FloorPlan plan) {
        Map<String, Integer> minutes = plan.minutes();
        for (PlayerEntity player : roster) {
            playerHandler.assignMinutes(player, minutes.getOrDefault(player.id.toString(), 0));
        }
    }

    private static List<String> ids(List<PlayerEntity> roster) {
        return roster.stream().map(player -> player.id.toString()).toList();
    }

    private static List<Integer> minutes(List<PlayerEntity> roster) {
        return roster.stream().map(player -> player.minutes).toList();
    }
}
