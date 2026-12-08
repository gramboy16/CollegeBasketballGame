package com.program.game;

import com.program.career.CareerEntity;
import com.program.season.SeasonEntity;
import com.program.team.TeamEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class GameHandler {

    private final GameRepository games;
    private final PlayerGameStatsRepository stats;
    private final EntityManager em;

    public GameHandler(GameRepository games, PlayerGameStatsRepository stats, EntityManager em) {
        this.games = games;
        this.stats = stats;
        this.em = em;
    }

    public GameEntity insert(
            CareerEntity career,
            SeasonEntity season,
            TeamEntity home,
            TeamEntity away,
            boolean countsInStandings,
            boolean userCoached,
            int dayIndex
    ) {
        GameEntity game = new GameEntity();
        game.id = UUID.randomUUID();
        game.career = career;
        game.season = season;
        game.dayIndex = dayIndex;
        game.homeTeam = home;
        game.awayTeam = away;
        game.countsInStandings = countsInStandings;
        game.userCoached = userCoached;
        game.seed = home.id.getLeastSignificantBits() ^ away.id.getMostSignificantBits();
        em.persist(game);
        return game;
    }

    public void record(GameEntity game, int homeScore, int awayScore, String engine, String highlights, String opponentBox) {
        game.homeScore = homeScore;
        game.awayScore = awayScore;
        game.engine = engine;
        game.highlights = highlights;
        game.opponentBox = opponentBox;
    }

    public void addStat(PlayerGameStatsEntity stat) {
        em.persist(stat);
    }

    public List<PlayerGameStatsEntity> lines(UUID gameId) {
        return stats.findByGame_Id(gameId);
    }

    public Optional<GameEntity> lastUserGame(UUID seasonId) {
        return games.findFirstBySeason_IdAndUserCoachedTrueAndHomeScoreIsNotNullOrderByDayIndexDesc(seasonId);
    }

    public Optional<GameEntity> nextUnplayedUserGame(UUID seasonId, int dayIndex) {
        return games.findFirstBySeason_IdAndUserCoachedTrueAndHomeScoreIsNullAndDayIndexGreaterThanEqualOrderByDayIndexAsc(
                seasonId,
                dayIndex
        );
    }

    public Optional<Integer> lastDay(UUID seasonId) {
        return games.findFirstBySeason_IdOrderByDayIndexDesc(seasonId).map(game -> game.dayIndex);
    }

    public List<GameEntity> countingFinals(UUID careerId) {
        return games.findByCareer_IdAndCountsInStandingsTrueAndHomeScoreIsNotNull(careerId);
    }
}
