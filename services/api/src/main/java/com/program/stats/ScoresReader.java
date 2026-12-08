package com.program.stats;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.game.GameEntity;
import com.program.game.GameRepository;
import com.program.game.PlayerGameStatsEntity;
import com.program.game.PlayerGameStatsRepository;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ScoresReader {

    private final CareerHandler careers;
    private final GameRepository games;
    private final PlayerGameStatsRepository stats;
    private final ObjectMapper mapper;

    public ScoresReader(
            CareerHandler careers,
            GameRepository games,
            PlayerGameStatsRepository stats,
            ObjectMapper mapper
    ) {
        this.careers = careers;
        this.games = games;
        this.stats = stats;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<FinalGame> finals(String sub, UUID careerId) {
        careers.requireOwned(sub, careerId);
        return games.findByCareer_IdAndHomeScoreIsNotNullOrderByDayIndexAscIdAsc(careerId).stream()
                .filter(game -> game.awayScore != null)
                .map(game -> new FinalGame(
                        game.id,
                        game.dayIndex,
                        game.homeTeam.name,
                        game.awayTeam.name,
                        game.homeScore,
                        game.awayScore,
                        game.userCoached,
                        game.countsInStandings
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleGame> schedule(String sub, UUID careerId) {
        careers.requireOwned(sub, careerId);
        List<GameEntity> listed = games.findByCareer_IdOrderByDayIndexAscIdAsc(careerId);
        Map<UUID, Integer> ranks = ScheduleRanks.of(records(listed));
        return listed.stream().map(game -> scheduled(game, ranks)).toList();
    }

    private List<ScheduleRanks.Record> records(List<GameEntity> listed) {
        Map<UUID, int[]> totals = new HashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (GameEntity game : listed) {
            names.putIfAbsent(game.homeTeam.id, game.homeTeam.name);
            names.putIfAbsent(game.awayTeam.id, game.awayTeam.name);
            totals.putIfAbsent(game.homeTeam.id, new int[2]);
            totals.putIfAbsent(game.awayTeam.id, new int[2]);
            if (!game.countsInStandings || game.homeScore == null || game.awayScore == null) {
                continue;
            }
            if (game.homeScore > game.awayScore) {
                totals.get(game.homeTeam.id)[0]++;
                totals.get(game.awayTeam.id)[1]++;
            } else if (game.awayScore > game.homeScore) {
                totals.get(game.awayTeam.id)[0]++;
                totals.get(game.homeTeam.id)[1]++;
            }
        }
        List<ScheduleRanks.Record> records = new ArrayList<>();
        for (Map.Entry<UUID, int[]> entry : totals.entrySet()) {
            records.add(new ScheduleRanks.Record(
                    entry.getKey(),
                    names.get(entry.getKey()),
                    entry.getValue()[0],
                    entry.getValue()[1]
            ));
        }
        return records;
    }

    private ScheduleGame scheduled(GameEntity game, Map<UUID, Integer> ranks) {
        return new ScheduleGame(
                game.id,
                game.dayIndex,
                game.homeTeam.name,
                game.awayTeam.name,
                game.homeTeam.conference.name,
                game.awayTeam.conference.name,
                game.homeScore,
                game.awayScore,
                game.userCoached,
                game.countsInStandings,
                ranks.get(game.homeTeam.id),
                ranks.get(game.awayTeam.id)
        );
    }

    @Transactional(readOnly = true)
    public GameBox box(String sub, UUID careerId, UUID gameId) {
        CareerEntity career = careers.requireOwned(sub, careerId);
        GameEntity game = games.findById(gameId).orElseThrow(this::missing);
        if (!game.career.id.equals(career.id)) {
            throw missing();
        }
        if (game.homeScore == null || game.awayScore == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "That game has no score.");
        }
        UUID userTeamId = career.currentSeason.userTeam.id;
        List<PlayerGameStatsEntity> lines = new ArrayList<>(stats.findByGame_Id(game.id));
        lines.sort(Comparator.comparingInt((PlayerGameStatsEntity line) -> line.player.slot)
                .thenComparing(line -> line.player.id));
        return new GameBox(
                game.id,
                game.dayIndex,
                game.userCoached,
                game.countsInStandings,
                highlights(game.highlights),
                side(game.homeTeam.name, game.homeScore, game.homeTeam.id.equals(userTeamId), lines, game.homeTeam.id),
                side(game.awayTeam.name, game.awayScore, game.awayTeam.id.equals(userTeamId), lines, game.awayTeam.id)
        );
    }

    private ScoreSide side(String name, int score, boolean userTeam, List<PlayerGameStatsEntity> lines, UUID teamId) {
        List<ScoreLine> players = new ArrayList<>();
        for (PlayerGameStatsEntity line : lines) {
            if (line.player.team != null && teamId.equals(line.player.team.id)) {
                players.add(scoreLine(line));
            }
        }
        return new ScoreSide(name, score, userTeam, players);
    }

    private ScoreLine scoreLine(PlayerGameStatsEntity line) {
        return new ScoreLine(
                line.player.id,
                line.player.name,
                line.minutes,
                line.points,
                line.rebounds,
                line.assists,
                line.steals,
                line.blocks,
                line.turnovers,
                line.fgm,
                line.fga,
                line.tpm,
                line.tpa,
                line.ftm,
                line.fta
        );
    }

    private List<String> highlights(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<String> lines = mapper.readValue(json, new TypeReference<List<String>>() {});
            return lines == null ? List.of() : List.copyOf(lines);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "That game is not in this career.");
    }
}
