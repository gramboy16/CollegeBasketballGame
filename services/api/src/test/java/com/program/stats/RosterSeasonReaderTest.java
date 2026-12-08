package com.program.stats;

import com.program.game.GameEntity;
import com.program.game.PlayerGameStatsEntity;
import com.program.player.PlayerEntity;
import com.program.season.SeasonEntity;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RosterSeasonReaderTest {

    @Test
    void totalsIgnoreASeasonThatIsNotCurrent() {
        SeasonEntity current = season(2026);
        SeasonEntity earlier = season(2025);
        PlayerEntity player = player();
        PlayerEntity onlyEarlier = player();

        List<PlayerGameStatsEntity> lines = List.of(
                line(player, current, 22, 14, 8, 3, 1, 1, 5, 11, 2, 6, 2, 2),
                line(player, earlier, 40, 30, 10, 8, 4, 3, 12, 20, 4, 9, 2, 4),
                line(player, current, 18, 6, 4, 2, 0, 2, 2, 7, 1, 3, 1, 2),
                line(onlyEarlier, earlier, 15, 9, 4, 1, 1, 0, 4, 8, 0, 2, 1, 2)
        );

        Map<UUID, RosterSeason> totals = RosterSeasonReader.totals(current, lines);

        assertThat(totals).containsOnlyKeys(player.id);
        RosterSeason season = totals.get(player.id);
        assertThat(season.games()).isEqualTo(2);
        assertThat(season.minutesPlayed()).isEqualTo(40);
        assertThat(season.points()).isEqualTo(20);
        assertThat(season.rebounds()).isEqualTo(12);
        assertThat(season.assists()).isEqualTo(5);
        assertThat(season.steals()).isEqualTo(1);
        assertThat(season.blocks()).isEqualTo(3);
        assertThat(season.fieldGoalsMade()).isEqualTo(7);
        assertThat(season.fieldGoalsAttempted()).isEqualTo(18);
        assertThat(season.threesMade()).isEqualTo(3);
        assertThat(season.threesAttempted()).isEqualTo(9);
        assertThat(season.freeThrowsMade()).isEqualTo(3);
        assertThat(season.freeThrowsAttempted()).isEqualTo(4);
        assertThat(RosterSeason.NONE.games()).isZero();
        assertThat(RosterSeason.NONE.minutesPlayed()).isZero();
        assertThat(RosterSeason.NONE.points()).isZero();
    }

    private static SeasonEntity season(int year) {
        SeasonEntity season = new SeasonEntity();
        season.id = UUID.randomUUID();
        season.year = year;
        return season;
    }

    private static PlayerEntity player() {
        PlayerEntity player = new PlayerEntity();
        player.id = UUID.randomUUID();
        return player;
    }

    private static PlayerGameStatsEntity line(
            PlayerEntity player,
            SeasonEntity season,
            int minutes,
            int points,
            int rebounds,
            int assists,
            int steals,
            int blocks,
            int fgm,
            int fga,
            int tpm,
            int tpa,
            int ftm,
            int fta
    ) {
        GameEntity game = new GameEntity();
        game.id = UUID.randomUUID();
        game.season = season;
        game.countsInStandings = true;
        game.homeScore = 70;
        game.awayScore = 60;

        PlayerGameStatsEntity line = new PlayerGameStatsEntity();
        line.id = UUID.randomUUID();
        line.game = game;
        line.player = player;
        line.minutes = minutes;
        line.points = points;
        line.rebounds = rebounds;
        line.assists = assists;
        line.steals = steals;
        line.blocks = blocks;
        line.fgm = fgm;
        line.fga = fga;
        line.tpm = tpm;
        line.tpa = tpa;
        line.ftm = ftm;
        line.fta = fta;
        return line;
    }
}
