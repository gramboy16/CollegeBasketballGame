package com.program.team;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.player.LineupBuilder;
import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.sim.Balance;
import com.program.sim.Ratings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RosterReader {

    private final CareerHandler careerHandler;
    private final PlayerHandler playerHandler;

    public RosterReader(CareerHandler careerHandler, PlayerHandler playerHandler) {
        this.careerHandler = careerHandler;
        this.playerHandler = playerHandler;
    }

    @Transactional(readOnly = true)
    public Roster get(String sub, UUID careerId) {
        return of(careerHandler.requireOwned(sub, careerId));
    }

    public Roster of(CareerEntity career) {
        TeamEntity userTeam = career.currentSeason.userTeam;
        List<PlayerEntity> roster = playerHandler.roster(userTeam.id);
        int assigned = roster.stream().mapToInt(player -> player.minutes).sum();
        return new Roster(
                career.id,
                career.version,
                userTeam.name,
                assigned,
                Balance.MINUTES_TOTAL,
                roster.stream().map(this::player).toList()
        );
    }

    private RosterPlayer player(PlayerEntity player) {
        Ratings ratings = LineupBuilder.ratings(player);
        return new RosterPlayer(
                player.id,
                player.name,
                player.position,
                player.classYear,
                ratings.overall(),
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
                player.potential,
                player.minutes,
                player.morale,
                player.origin
        );
    }
}
