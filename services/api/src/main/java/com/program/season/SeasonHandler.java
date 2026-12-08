package com.program.season;

import com.program.career.CareerEntity;
import com.program.sim.Balance;
import com.program.team.TeamEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class SeasonHandler {

    private final EntityManager em;

    public SeasonHandler(EntityManager em) {
        this.em = em;
    }

    public SeasonEntity open(CareerEntity career, TeamEntity userTeam, LocalDate opensOn) {
        SeasonEntity season = new SeasonEntity();
        season.id = UUID.randomUUID();
        season.career = career;
        season.year = Balance.OPENING_SEASON_YEAR;
        season.opensOn = opensOn;
        season.currentDay = 0;
        season.phase = "PRESEASON";
        season.userTeam = userTeam;
        em.persist(season);
        return season;
    }

    public void setCurrentDay(SeasonEntity season, int day) {
        season.currentDay = day;
    }
}
