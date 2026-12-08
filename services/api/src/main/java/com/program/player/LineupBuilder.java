package com.program.player;

import com.program.sim.Defense;
import com.program.sim.FloorPlan;
import com.program.sim.GamePlan;
import com.program.sim.Pace;
import com.program.sim.Position;
import com.program.sim.Ratings;
import com.program.sim.ShotProfile;
import com.program.sim.SimPlayer;
import com.program.sim.SimTeam;
import com.program.team.TeamEntity;

import java.util.ArrayList;
import java.util.List;

public final class LineupBuilder {

    private LineupBuilder() {
    }

    public static SimTeam fromPlayers(TeamEntity team, List<PlayerEntity> players, GamePlan plan, boolean tactician, FloorPlan floorPlan) {
        List<SimPlayer> simPlayers = new ArrayList<>();
        for (PlayerEntity player : players) {
            simPlayers.add(new SimPlayer(
                    player.id.toString(),
                    player.name,
                    team.id.toString(),
                    Position.valueOf(player.position),
                    ratings(player),
                    player.minutes
            ));
        }
        return new SimTeam(team.id.toString(), team.name, simPlayers, plan, tactician, floorPlan);
    }

    public static SimTeam opponent(TeamEntity team, Places places) {
        List<RosterGenerator.GeneratedPlayer> generated = RosterGenerator.generate(
                team.id.getMostSignificantBits(),
                team.prestige,
                places
        );
        List<SimPlayer> simPlayers = new ArrayList<>();
        for (int i = 0; i < generated.size(); i++) {
            RosterGenerator.GeneratedPlayer player = generated.get(i);
            simPlayers.add(new SimPlayer(
                    "opp-" + i,
                    player.name(),
                    team.id.toString(),
                    player.position(),
                    player.ratings(),
                    player.minutes()
            ));
        }
        return new SimTeam(team.id.toString(), team.name, simPlayers, planOf(team), false, null);
    }

    public static GamePlan planOf(TeamEntity team) {
        return new GamePlan(Pace.valueOf(team.pace), ShotProfile.valueOf(team.shotProfile), Defense.valueOf(team.defense));
    }

    public static Ratings ratings(PlayerEntity player) {
        return new Ratings(
                player.finishing,
                player.midrange,
                player.threeRating,
                player.playmaking,
                player.handle,
                player.rebound,
                player.perimeterDefense,
                player.interiorDefense,
                player.stamina,
                player.iq,
                player.potential
        );
    }
}
