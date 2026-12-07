package com.program.stats;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.player.LineupBuilder;
import com.program.player.PlayerEntity;
import com.program.player.PlayerRepository;
import com.program.team.TeamEntity;
import com.program.team.TeamRepository;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class TeamDirectoryReader {

    private final CareerHandler careers;
    private final TeamRepository teams;
    private final PlayerRepository players;

    public TeamDirectoryReader(CareerHandler careers, TeamRepository teams, PlayerRepository players) {
        this.careers = careers;
        this.teams = teams;
        this.players = players;
    }

    @Transactional(readOnly = true)
    public List<CareerTeam> list(String sub, UUID careerId) {
        careers.requireOwned(sub, careerId);
        return teams.findByCareer_Id(careerId).stream()
                .sorted(Comparator.comparing((TeamEntity team) -> team.conference.name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(team -> team.name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(team -> team.id))
                .map(team -> new CareerTeam(
                        team.id,
                        team.name,
                        team.conference.name,
                        team.prestige,
                        team.userControlled
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public TeamRoster team(String sub, UUID careerId, UUID teamId) {
        CareerEntity career = careers.requireOwned(sub, careerId);
        TeamEntity team = teams.findById(teamId).orElseThrow(this::missing);
        if (!team.career.id.equals(career.id)) {
            throw missing();
        }
        List<TeamRosterPlayer> roster = players.findByTeam_IdOrderBySlotAsc(team.id).stream()
                .map(this::player)
                .toList();
        return new TeamRoster(team.id, team.name, team.userControlled, roster);
    }

    private TeamRosterPlayer player(PlayerEntity player) {
        return new TeamRosterPlayer(
                player.id,
                player.name,
                player.position,
                player.classYear,
                LineupBuilder.ratings(player).overall(),
                player.hometown,
                player.minutes
        );
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", "That team is not in this career.");
    }
}
