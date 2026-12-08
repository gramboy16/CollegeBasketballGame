package com.program.season;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.game.GameScheduler;
import com.program.game.SeasonSchedule;
import com.program.sim.Balance;
import com.program.team.TeamEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SeasonInstantiator {

    private final SeasonHandler seasonHandler;
    private final CareerHandler careerHandler;
    private final GameScheduler gameScheduler;

    public SeasonInstantiator(SeasonHandler seasonHandler, CareerHandler careerHandler, GameScheduler gameScheduler) {
        this.seasonHandler = seasonHandler;
        this.careerHandler = careerHandler;
        this.gameScheduler = gameScheduler;
    }

    public SeasonEntity open(CareerEntity career, TeamEntity userTeam, List<TeamEntity> teams) {
        SeasonEntity season = seasonHandler.open(
                career,
                userTeam,
                SeasonSchedule.opensOn(Balance.OPENING_SEASON_YEAR)
        );
        careerHandler.attachSeason(career, season);
        gameScheduler.schedule(career, season, userTeam, teams);
        return season;
    }
}
