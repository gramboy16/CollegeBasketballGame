package com.program.team;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.player.LineupBuilder;
import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.sim.Balance;
import com.program.sim.Ratings;
import com.program.stats.RosterSeason;
import com.program.stats.RosterSeasonReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RosterReader {

    private final CareerHandler careerHandler;
    private final PlayerHandler playerHandler;
    private final RosterSeasonReader rosterSeasonReader;
    private final PairMinutesHandler pairMinutesHandler;

    public RosterReader(CareerHandler careerHandler, PlayerHandler playerHandler, RosterSeasonReader rosterSeasonReader, PairMinutesHandler pairMinutesHandler) {
        this.careerHandler = careerHandler;
        this.playerHandler = playerHandler;
        this.rosterSeasonReader = rosterSeasonReader;
        this.pairMinutesHandler = pairMinutesHandler;
    }

    @Transactional(readOnly = true)
    public Roster get(String sub, UUID careerId) {
        return of(careerHandler.requireOwned(sub, careerId));
    }

    public Roster of(CareerEntity career) {
        TeamEntity userTeam = career.currentSeason.userTeam;
        List<PlayerEntity> roster = playerHandler.roster(userTeam.id);
        int assigned = roster.stream().mapToInt(player -> player.minutes).sum();
        Map<UUID, RosterSeason> seasons = rosterSeasonReader.read(career);
        return new Roster(
                career.id,
                career.version,
                userTeam.name,
                assigned,
                Balance.MINUTES_TOTAL,
                roster.stream().map(player -> player(player, seasons.getOrDefault(player.id, RosterSeason.NONE))).toList(),
                pairMinutesHandler.shared(career.currentSeason.id, roster.stream().map(player -> player.id).toList())
        );
    }

    private RosterPlayer player(PlayerEntity player, RosterSeason season) {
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
                player.origin,
                player.hometown,
                player.state,
                player.height,
                player.weight,
                player.wingspan,
                player.recruitingRank,
                season,
                player.chartPosition,
                player.chartString
        );
    }
}
