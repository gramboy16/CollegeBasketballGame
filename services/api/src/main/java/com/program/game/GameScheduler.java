package com.program.game;

import com.program.career.CareerEntity;
import com.program.event.EventHandler;
import com.program.season.SeasonEntity;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;

@Service
public class GameScheduler {

    private final GameHandler gameHandler;
    private final EventHandler eventHandler;

    public GameScheduler(GameHandler gameHandler, EventHandler eventHandler) {
        this.gameHandler = gameHandler;
        this.eventHandler = eventHandler;
    }

    public void schedule(CareerEntity career, SeasonEntity season, TeamEntity home, TeamEntity away) {
        GameEntity game = gameHandler.insert(career, season, home, away, false, true, 0);
        eventHandler.add(career, season, game, 0, "PREP");
        eventHandler.add(career, season, game, 1, "GAME");
    }
}
