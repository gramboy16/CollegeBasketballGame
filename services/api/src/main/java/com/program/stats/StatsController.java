package com.program.stats;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StandingsReader standingsReader;
    private final TeamDirectoryReader teamDirectoryReader;
    private final LeadersReader leadersReader;
    private final ScoresReader scoresReader;
    private final PlayerCardReader playerCardReader;

    public StatsController(
            StandingsReader standingsReader,
            TeamDirectoryReader teamDirectoryReader,
            LeadersReader leadersReader,
            ScoresReader scoresReader,
            PlayerCardReader playerCardReader
    ) {
        this.standingsReader = standingsReader;
        this.teamDirectoryReader = teamDirectoryReader;
        this.leadersReader = leadersReader;
        this.scoresReader = scoresReader;
        this.playerCardReader = playerCardReader;
    }

    @GetMapping("/careers/{id}/standings")
    public List<Standing> standings(@PathVariable UUID id, Authentication authentication) {
        return standingsReader.standings(authentication.getName(), id);
    }

    @GetMapping("/careers/{id}/teams")
    public List<CareerTeam> teams(@PathVariable UUID id, Authentication authentication) {
        return teamDirectoryReader.list(authentication.getName(), id);
    }

    @GetMapping("/careers/{id}/teams/{teamId}")
    public TeamRoster team(@PathVariable UUID id, @PathVariable UUID teamId, Authentication authentication) {
        return teamDirectoryReader.team(authentication.getName(), id, teamId);
    }

    @GetMapping("/careers/{id}/leaders")
    public List<Leader> leaders(
            @PathVariable UUID id,
            @RequestParam(name = "stat", required = false) String stat,
            Authentication authentication
    ) {
        return leadersReader.leaders(authentication.getName(), id, stat);
    }

    @GetMapping("/careers/{id}/games")
    public List<FinalGame> games(@PathVariable UUID id, Authentication authentication) {
        return scoresReader.finals(authentication.getName(), id);
    }

    @GetMapping("/careers/{id}/schedule")
    public List<ScheduleGame> schedule(@PathVariable UUID id, Authentication authentication) {
        return scoresReader.schedule(authentication.getName(), id);
    }

    @GetMapping("/careers/{id}/players/{playerId}")
    public PlayerCard player(@PathVariable UUID id, @PathVariable UUID playerId, Authentication authentication) {
        return playerCardReader.card(authentication.getName(), id, playerId);
    }

    @GetMapping("/careers/{id}/games/{gameId}")
    public GameBox game(@PathVariable UUID id, @PathVariable UUID gameId, Authentication authentication) {
        return scoresReader.box(authentication.getName(), id, gameId);
    }
}
