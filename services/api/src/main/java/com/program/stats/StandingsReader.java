package com.program.stats;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.game.GameEntity;
import com.program.game.GameRepository;
import com.program.team.TeamEntity;
import com.program.team.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StandingsReader {

    static final String NON_CONFERENCE = "Non-conference";

    private final CareerHandler careers;
    private final TeamRepository teams;
    private final GameRepository games;

    public StandingsReader(CareerHandler careers, TeamRepository teams, GameRepository games) {
        this.careers = careers;
        this.teams = teams;
        this.games = games;
    }

    @Transactional(readOnly = true)
    public List<Standing> standings(String sub, UUID careerId) {
        CareerEntity career = careers.requireOwned(sub, careerId);
        UUID userConferenceId = career.currentSeason.userTeam.conference.id;
        List<TeamEntity> conferenceTeams = teams.findByCareer_Id(careerId).stream()
                .filter(team -> !NON_CONFERENCE.equals(team.conference.name))
                .toList();
        Map<UUID, int[]> records = new HashMap<>();
        for (TeamEntity team : conferenceTeams) {
            records.put(team.id, new int[4]);
        }
        for (GameEntity game : games.findByCareer_IdAndCountsInStandingsTrueAndHomeScoreIsNotNull(careerId)) {
            if (game.homeScore == null || game.awayScore == null) {
                continue;
            }
            boolean conferenceGame = userConferenceId.equals(game.homeTeam.conference.id)
                    && userConferenceId.equals(game.awayTeam.conference.id);
            mark(records, game.homeTeam.id, game.homeScore, game.awayScore, conferenceGame);
            mark(records, game.awayTeam.id, game.awayScore, game.homeScore, conferenceGame);
        }
        return conferenceTeams.stream()
                .map(team -> row(team, records.get(team.id)))
                .sorted(Comparator.comparingInt(Standing::conferenceWins).reversed()
                        .thenComparingInt(Standing::conferenceLosses)
                        .thenComparing(Standing::name)
                        .thenComparing(Standing::id))
                .toList();
    }

    private static void mark(Map<UUID, int[]> records, UUID teamId, int scored, int allowed, boolean conferenceGame) {
        int[] record = records.get(teamId);
        if (record == null || scored == allowed) {
            return;
        }
        int win = scored > allowed ? 1 : 0;
        record[2] += win;
        record[3] += 1 - win;
        if (conferenceGame) {
            record[0] += win;
            record[1] += 1 - win;
        }
    }

    private static Standing row(TeamEntity team, int[] record) {
        return new Standing(team.id, team.name, record[0], record[1], record[2], record[3]);
    }
}
