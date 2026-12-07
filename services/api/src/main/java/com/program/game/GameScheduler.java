package com.program.game;

import com.program.career.CareerEntity;
import com.program.event.EventHandler;
import com.program.season.SeasonEntity;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GameScheduler {

    private static final String NON_CONFERENCE = "Non-conference";

    private final GameHandler gameHandler;
    private final EventHandler eventHandler;

    public GameScheduler(GameHandler gameHandler, EventHandler eventHandler) {
        this.gameHandler = gameHandler;
        this.eventHandler = eventHandler;
    }

    public void schedule(CareerEntity career, SeasonEntity season, TeamEntity userTeam, List<TeamEntity> teams) {
        List<TeamEntity> lakes = new ArrayList<>();
        List<TeamEntity> opponents = new ArrayList<>();
        for (TeamEntity team : teams) {
            if (NON_CONFERENCE.equals(team.conference.name)) {
                opponents.add(team);
            } else {
                lakes.add(team);
            }
        }
        Map<String, TeamEntity> byId = new HashMap<>();
        List<String> lakeIds = ids(lakes, byId);
        List<String> opponentIds = ids(opponents, byId);
        SeasonSchedule.Result result = SeasonSchedule.schedule(lakeIds, opponentIds, userTeam.id.toString());
        List<GameEntity> saved = new ArrayList<>();
        for (SeasonSchedule.Game game : result.games()) {
            saved.add(gameHandler.insert(
                    career,
                    season,
                    byId.get(game.homeId()),
                    byId.get(game.awayId()),
                    game.countsInStandings(),
                    game.userCoached(),
                    game.dayIndex()
            ));
        }
        for (SeasonSchedule.Event event : result.events()) {
            if (event.gameIndex() == null) {
                eventHandler.add(career, season, event.seq(), event.dayIndex(), event.kind());
            } else {
                eventHandler.add(career, season, saved.get(event.gameIndex()), event.seq(), event.kind());
            }
        }
    }

    private static List<String> ids(List<TeamEntity> teams, Map<String, TeamEntity> byId) {
        List<String> ids = new ArrayList<>();
        for (TeamEntity team : teams) {
            String id = team.id.toString();
            ids.add(id);
            byId.put(id, team);
        }
        return ids;
    }
}
