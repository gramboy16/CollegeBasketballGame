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
import com.program.sim.GamePlan;
import com.program.sim.GameResult;
import com.program.sim.PossessionEngine;
import com.program.sim.SimTeam;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GameRunner {

    private final PlayerHandler playerHandler;
    private final CoachHandler coachHandler;
    private final GameHandler gameHandler;
    private final PlacesReader places;
    private final ObjectMapper mapper;
    private final PossessionEngine engine = new PossessionEngine();

    public GameRunner(
            PlayerHandler playerHandler,
            CoachHandler coachHandler,
            GameHandler gameHandler,
            PlacesReader places,
            ObjectMapper mapper
    ) {
        this.playerHandler = playerHandler;
        this.coachHandler = coachHandler;
        this.gameHandler = gameHandler;
        this.places = places;
        this.mapper = mapper;
    }

    public void play(CareerEntity career, SeasonEntity season, GameEntity game) {
        TeamEntity userTeam = season.userTeam;
        boolean userHome = game.homeTeam.id.equals(userTeam.id);
        TeamEntity opponentTeam = userHome ? game.awayTeam : game.homeTeam;
        List<PlayerEntity> roster = playerHandler.roster(userTeam.id);
        var coach = coachHandler.requireByCareer(career.id);
        GamePlan plan = LineupBuilder.planOf(userTeam);
        SimTeam user = LineupBuilder.fromPlayers(userTeam, roster, plan, "TACTICIAN".equals(coach.focus));
        SimTeam opponent = LineupBuilder.opponent(opponentTeam, places.builtIn());
        GameResult result = engine.play(userHome ? user : opponent, userHome ? opponent : user, game.seed);

        Map<String, PlayerEntity> byId = roster.stream().collect(Collectors.toMap(player -> player.id.toString(), Function.identity()));
        List<BoxPlayer> opponentLines = new ArrayList<>();
        for (BoxLine line : result.boxScore()) {
            if (userTeam.id.toString().equals(line.teamId())) {
                PlayerEntity player = byId.get(line.playerId());
                if (player == null) {
                    throw new IllegalStateException("sim returned an unknown player");
                }
                gameHandler.addStat(statLine(career, game, player, line));
            } else {
                opponentLines.add(boxPlayer(line));
            }
        }
        gameHandler.record(game, result.homeScore(), result.awayScore(), "POSSESSION", json(result.highlights()), json(opponentLines));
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
