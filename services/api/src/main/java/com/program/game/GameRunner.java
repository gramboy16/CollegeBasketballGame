package com.program.game;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.program.career.CareerEntity;
import com.program.coach.CoachHandler;
import com.program.player.LineupBuilder;
import com.program.player.PlacesReader;
import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.season.SeasonEntity;
import com.program.sim.BoxLine;
import com.program.sim.GameResult;
import com.program.sim.PossessionEngine;
import com.program.sim.FloorPlan;
import com.program.sim.SimTeam;
import com.program.team.PairMinutesHandler;
import com.program.team.RotationHandler;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GameRunner {

    private final PlayerHandler playerHandler;
    private final CoachHandler coachHandler;
    private final GameHandler gameHandler;
    private final PlacesReader places;
    private final RotationHandler rotationHandler;
    private final PairMinutesHandler pairMinutesHandler;
    private final PairMinutesRecord pairMinutesRecord;
    private final ObjectMapper mapper;
    private final PossessionEngine engine = new PossessionEngine();

    public GameRunner(
            PlayerHandler playerHandler,
            CoachHandler coachHandler,
            GameHandler gameHandler,
            PlacesReader places,
            RotationHandler rotationHandler,
            PairMinutesHandler pairMinutesHandler,
            PairMinutesRecord pairMinutesRecord,
            ObjectMapper mapper
    ) {
        this.playerHandler = playerHandler;
        this.coachHandler = coachHandler;
        this.gameHandler = gameHandler;
        this.places = places;
        this.rotationHandler = rotationHandler;
        this.pairMinutesHandler = pairMinutesHandler;
        this.pairMinutesRecord = pairMinutesRecord;
        this.mapper = mapper;
    }

    public void play(CareerEntity career, SeasonEntity season, GameEntity game) {
        TeamEntity homeTeam = game.homeTeam;
        TeamEntity awayTeam = game.awayTeam;
        List<PlayerEntity> homeRoster = playerHandler.roster(homeTeam.id);
        List<PlayerEntity> awayRoster = playerHandler.roster(awayTeam.id);
        var coach = coachHandler.requireByCareer(career.id);
        boolean tactician = "TACTICIAN".equals(coach.focus);
        UUID userTeamId = season.userTeam.id;
        SimTeam home = lineup(
                homeTeam,
                homeRoster,
                tactician && homeTeam.id.equals(userTeamId),
                homeTeam.id.equals(userTeamId),
                pairMinutesHandler.among(season.id, ids(homeRoster))
        );
        SimTeam away = lineup(
                awayTeam,
                awayRoster,
                tactician && awayTeam.id.equals(userTeamId),
                awayTeam.id.equals(userTeamId),
                pairMinutesHandler.among(season.id, ids(awayRoster))
        );
        GameResult result = engine.play(home, away, game.seed);

        Map<String, PlayerEntity> byId = new HashMap<>();
        for (PlayerEntity player : homeRoster) {
            byId.put(player.id.toString(), player);
        }
        for (PlayerEntity player : awayRoster) {
            byId.put(player.id.toString(), player);
        }
        List<BoxPlayer> generated = new ArrayList<>();
        for (BoxLine line : result.boxScore()) {
            boolean homeLine = homeTeam.id.toString().equals(line.teamId());
            List<PlayerEntity> roster = homeLine ? homeRoster : awayRoster;
            if (roster.isEmpty()) {
                generated.add(boxPlayer(line));
            } else {
                PlayerEntity player = byId.get(line.playerId());
                if (player == null) {
                    throw new IllegalStateException("sim returned an unknown player");
                }
                gameHandler.addStat(statLine(career, game, player, line));
            }
        }
        String highlights = game.userCoached ? json(result.highlights()) : null;
        String opponentBox = generated.isEmpty() ? null : json(generated);
        gameHandler.record(game, result.homeScore(), result.awayScore(), "POSSESSION", highlights, opponentBox);
        pairMinutesRecord.record(season, result, home, away);
    }

    private SimTeam lineup(TeamEntity team, List<PlayerEntity> roster, boolean tactician, boolean scripted, Map<String, Integer> shared) {
        if (roster.isEmpty()) {
            return LineupBuilder.opponent(team, places.builtIn());
        }
        FloorPlan floorPlan = scripted ? rotationHandler.ensure(team, roster) : null;
        return LineupBuilder.fromPlayers(team, roster, LineupBuilder.planOf(team), tactician, floorPlan, shared);
    }

    private static List<UUID> ids(List<PlayerEntity> roster) {
        List<UUID> ids = new ArrayList<>();
        for (PlayerEntity player : roster) {
            ids.add(player.id);
        }
        return ids;
    }

    private PlayerGameStatsEntity statLine(CareerEntity career, GameEntity game, PlayerEntity player, BoxLine line) {
        PlayerGameStatsEntity stat = new PlayerGameStatsEntity();
        stat.id = UUID.randomUUID();
        stat.career = career;
        stat.game = game;
        stat.player = player;
        stat.minutes = line.minutes();
        stat.points = line.points();
        stat.rebounds = line.rebounds();
        stat.assists = line.assists();
        stat.steals = line.steals();
        stat.blocks = line.blocks();
        stat.turnovers = line.turnovers();
        stat.fgm = line.fieldGoalsMade();
        stat.fga = line.fieldGoalsAttempted();
        stat.tpm = line.threesMade();
        stat.tpa = line.threesAttempted();
        stat.ftm = line.freeThrowsMade();
        stat.fta = line.freeThrowsAttempted();
        return stat;
    }

    private BoxPlayer boxPlayer(BoxLine line) {
        return new BoxPlayer(
                line.playerId(),
                line.playerName(),
                line.minutes(),
                line.points(),
                line.rebounds(),
                line.assists(),
                line.steals(),
                line.blocks(),
                line.turnovers(),
                line.fieldGoalsMade(),
                line.fieldGoalsAttempted(),
                line.threesMade(),
                line.threesAttempted(),
                line.freeThrowsMade(),
                line.freeThrowsAttempted()
        );
    }

    private String json(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
