package com.program.stats;

import com.program.career.CareerHandler;
import com.program.game.PlayerGameStatsEntity;
import com.program.game.PlayerGameStatsRepository;
import com.program.player.LineupBuilder;
import com.program.player.PlayerEntity;
import com.program.player.PlayerRepository;
import com.program.sim.Ratings;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class PlayerCardReader {

    private static final int LEAN = 8;

    private final CareerHandler careers;
    private final PlayerRepository players;
    private final PlayerGameStatsRepository stats;

    public PlayerCardReader(CareerHandler careers, PlayerRepository players, PlayerGameStatsRepository stats) {
        this.careers = careers;
        this.players = players;
        this.stats = stats;
    }

    @Transactional(readOnly = true)
    public PlayerCard card(String sub, UUID careerId, UUID playerId) {
        careers.requireOwned(sub, careerId);
        PlayerEntity player = players.findById(playerId).orElseThrow(this::missing);
        if (!player.career.id.equals(careerId)) {
            throw missing();
        }
        Ratings ratings = LineupBuilder.ratings(player);
        List<PlayerSeason> years = years(player.id, stats.findCountingLines(careerId));
        UUID teamId = player.team == null ? null : player.team.id;
        String teamName = player.team == null ? "" : player.team.name;
        return new PlayerCard(
                player.id,
                player.name,
                player.position,
                player.classYear,
                teamId,
                teamName,
                player.height,
                player.weight,
                player.wingspan,
                player.hometown,
                player.state,
                player.recruitingRank,
                stars(player.recruitingRank),
                ratings.overall(),
                new PlayerRatings(
                        ratings.finishing(),
                        ratings.midrange(),
                        ratings.three(),
                        ratings.playmaking(),
                        ratings.handle(),
                        ratings.rebound(),
                        ratings.perimeterDefense(),
                        ratings.interiorDefense(),
                        ratings.stamina(),
                        ratings.iq(),
                        ratings.potential()
                ),
                years,
                tendencies(ratings),
                List.of()
        );
    }

    /** A lower rank is better. An empty rank is unranked and has no stars. */
    public static int stars(Integer rank) {
        if (rank == null) {
            return 0;
        }
        if (rank <= 50) {
            return 5;
        }
        if (rank <= 150) {
            return 4;
        }
        if (rank <= 300) {
            return 3;
        }
        if (rank <= 500) {
            return 2;
        }
        return 1;
    }

    private static List<PlayerSeason> years(UUID playerId, List<PlayerGameStatsEntity> lines) {
        Map<Integer, Totals> byYear = new TreeMap<>(Comparator.reverseOrder());
        for (PlayerGameStatsEntity line : lines) {
            if (!line.player.id.equals(playerId)) {
                continue;
            }
            byYear.computeIfAbsent(line.game.season.year, Totals::new).add(line);
        }
        List<PlayerSeason> seasons = new ArrayList<>();
        for (Totals totals : byYear.values()) {
            seasons.add(totals.season());
        }
        return seasons;
    }

    private static final class Totals {
        private final int year;
        private int games;
        private int minutes;
        private int points;
        private int rebounds;
        private int assists;
        private int steals;
        private int blocks;
        private int turnovers;
        private int fgm;
        private int fga;
        private int tpm;
        private int tpa;
        private int ftm;
        private int fta;

        private Totals(int year) {
            this.year = year;
        }

        private void add(PlayerGameStatsEntity line) {
            games++;
            minutes += line.minutes;
            points += line.points;
            rebounds += line.rebounds;
            assists += line.assists;
            steals += line.steals;
            blocks += line.blocks;
            turnovers += line.turnovers;
            fgm += line.fgm;
            fga += line.fga;
            tpm += line.tpm;
            tpa += line.tpa;
            ftm += line.ftm;
            fta += line.fta;
        }

        private PlayerSeason season() {
            return new PlayerSeason(year, games, minutes, points, rebounds, assists, steals, blocks, turnovers, fgm, fga, tpm, tpa, ftm, fta);
        }
    }

    private static List<PlayerTendency> tendencies(Ratings ratings) {
        int shot = Math.max(1, ratings.finishing() + ratings.midrange() + ratings.three());
        int rim = percent(ratings.finishing(), shot);
        int mid = percent(ratings.midrange(), shot);
        int three = 100 - rim - mid;
        String creation = lean(ratings.playmaking(), ratings.handle(), "Looks for the pass.", "Puts it on the floor.", "Mixes the pass and the dribble.");
        String defense = lean(ratings.perimeterDefense(), ratings.interiorDefense(), "Guards on the perimeter.", "Protects the paint.", "Defends both ends of the floor.");
        return List.of(
                new PlayerTendency("Shot", rim + "% rim, " + mid + "% mid, " + three + "% three."),
                new PlayerTendency("Creation", creation),
                new PlayerTendency("Defense", defense)
        );
    }

    private static String lean(int left, int right, String leftText, String rightText, String even) {
        if (left >= right + LEAN) {
            return leftText;
        }
        if (right >= left + LEAN) {
            return rightText;
        }
        return even;
    }

    private static int percent(int part, int total) {
        return (int) Math.round(100.0 * part / total);
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "That player is not in this career.");
    }
}
