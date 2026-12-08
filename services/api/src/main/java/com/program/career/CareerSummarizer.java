package com.program.career;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.program.coach.CoachEntity;
import com.program.coach.CoachHandler;
import com.program.event.EventEntity;
import com.program.event.EventHandler;
import com.program.event.NextEvent;
import com.program.game.BoxPlayer;
import com.program.game.BoxTeam;
import com.program.game.GameEntity;
import com.program.game.GameHandler;
import com.program.game.LastResult;
import com.program.game.PlayerGameStatsEntity;
import com.program.job.JobHandler;
import com.program.season.SeasonEntity;
import com.program.team.GamePlanView;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class CareerSummarizer {

    private final CareerHandler careerHandler;
    private final CoachHandler coachHandler;
    private final JobHandler jobHandler;
    private final GameHandler gameHandler;
    private final EventHandler eventHandler;
    private final ObjectMapper mapper;

    public CareerSummarizer(
            CareerHandler careerHandler,
            CoachHandler coachHandler,
            JobHandler jobHandler,
            GameHandler gameHandler,
            EventHandler eventHandler,
            ObjectMapper mapper
    ) {
        this.careerHandler = careerHandler;
        this.coachHandler = coachHandler;
        this.jobHandler = jobHandler;
        this.gameHandler = gameHandler;
        this.eventHandler = eventHandler;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CurrentCareer current(String sub) {
        return careerHandler.findBySub(sub)
                .map(career -> new CurrentCareer(of(career)))
                .orElse(new CurrentCareer(null));
    }

    @Transactional(readOnly = true)
    public Office get(String sub, UUID careerId) {
        return of(careerHandler.requireOwned(sub, careerId));
    }

    public Office of(CareerEntity career) {
        CoachEntity coach = coachHandler.requireByCareer(career.id);
        var job = jobHandler.requireOpen(career.id);
        SeasonEntity season = career.currentSeason;
        TeamEntity userTeam = season.userTeam;
        int[] record = record(career.id, userTeam.id);
        EventEntity pending = eventHandler.findPending(season.id);
        GameEntity last = gameHandler.lastUserGame(season.id).orElse(null);
        return new Office(
                career.id,
                career.version,
                coach.name,
                coach.focus,
                coach.reputation,
                userTeam.name,
                userTeam.prestige,
                userTeam.conference.name,
                record[0],
                record[1],
                job.security,
                season.year,
                season.phase,
                season.opensOn,
                season.currentDay,
                new GamePlanView(userTeam.pace, userTeam.shotProfile, userTeam.defense),
                pending == null ? null : nextEvent(pending, userTeam, season.opensOn),
                last == null ? null : lastResult(last, userTeam)
        );
    }

    private NextEvent nextEvent(EventEntity event, TeamEntity userTeam, LocalDate opensOn) {
        String when = opensOn.plusDays(event.dayIndex).toString();
        if ("SLATE".equals(event.kind)) {
            return new NextEvent(
                    event.kind,
                    event.dayIndex,
                    "The other games on " + when + " are being resolved.",
                    false,
                    null
            );
        }
        GameEntity game = event.game;
        if (game == null) {
            return new NextEvent(event.kind, event.dayIndex, "No game on " + when + ".", false, null);
        }
        boolean userHome = game.homeTeam.id.equals(userTeam.id);
        String opponent = userHome ? game.awayTeam.name : game.homeTeam.name;
        String site = userHome ? "at home" : "on the road";
        String counting = game.countsInStandings ? "" : " This game does not count in the standings.";
        if ("PREP".equals(event.kind)) {
            return new NextEvent(
                    "PREP",
                    event.dayIndex,
                    "Prep " + site + " against " + opponent + " on " + when + "." + counting,
                    false,
                    null
            );
        }
        return new NextEvent(
                event.kind,
                event.dayIndex,
                "Tip-off " + site + " against " + opponent + " on " + when + "." + counting,
                false,
                null
        );
    }

    private LastResult lastResult(GameEntity game, TeamEntity userTeam) {
        boolean userHome = game.homeTeam.id.equals(userTeam.id);
        TeamEntity opponentTeam = userHome ? game.awayTeam : game.homeTeam;
        List<PlayerGameStatsEntity> lines = gameHandler.lines(game.id);
        int userScore = userHome ? game.homeScore : game.awayScore;
        int opponentScore = userHome ? game.awayScore : game.homeScore;
        BoxTeam userBox = new BoxTeam(userTeam.name, true, userScore, boxFor(lines, userTeam, game.opponentBox));
        BoxTeam opponentBox = new BoxTeam(
                opponentTeam.name,
                false,
                opponentScore,
                boxFor(lines, opponentTeam, game.opponentBox)
        );
        return new LastResult(
                game.id,
                game.homeTeam.name,
                game.awayTeam.name,
                game.homeScore,
                game.awayScore,
                game.countsInStandings,
                userHome,
                read(game.highlights, new TypeReference<List<String>>() {}),
                List.of(userBox, opponentBox)
        );
    }

    private List<BoxPlayer> boxFor(List<PlayerGameStatsEntity> lines, TeamEntity team, String opponentBox) {
        List<BoxPlayer> boxed = lines.stream()
                .filter(line -> line.player.team != null && line.player.team.id.equals(team.id))
                .sorted(Comparator.comparingInt(line -> line.player.slot))
                .map(this::boxPlayer)
                .toList();
        if (!boxed.isEmpty()) {
            return boxed;
        }
        return read(opponentBox, new TypeReference<List<BoxPlayer>>() {});
    }

    private BoxPlayer boxPlayer(PlayerGameStatsEntity line) {
        return new BoxPlayer(
                line.player.id.toString(),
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

    private int[] record(UUID careerId, UUID userTeamId) {
        int wins = 0;
        int losses = 0;
        for (GameEntity game : gameHandler.countingFinals(careerId)) {
            boolean userHome = game.homeTeam.id.equals(userTeamId);
            boolean userAway = game.awayTeam.id.equals(userTeamId);
            if (!userHome && !userAway) {
                continue;
            }
            int userScore = userHome ? game.homeScore : game.awayScore;
            int opponentScore = userHome ? game.awayScore : game.homeScore;
            if (userScore > opponentScore) {
                wins++;
            } else if (opponentScore > userScore) {
                losses++;
            }
        }
        return new int[]{wins, losses};
    }

    private <T> T read(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            try {
                return mapper.readValue("[]", type);
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException(exception);
            }
        }
        try {
            return mapper.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
