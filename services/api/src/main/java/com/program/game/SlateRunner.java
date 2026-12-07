package com.program.game;

import com.program.career.CareerEntity;
import com.program.event.EventEntity;
import com.program.season.SeasonEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SlateRunner {

    private final EntityManager em;
    private final GameRunner gameRunner;

    public SlateRunner(EntityManager em, GameRunner gameRunner) {
        this.em = em;
        this.gameRunner = gameRunner;
    }

    public void play(CareerEntity career, SeasonEntity season, EventEntity event) {
        for (GameEntity game : unplayed(season.id, event.dayIndex)) {
            gameRunner.play(career, season, game);
        }
    }

    private List<GameEntity> unplayed(UUID seasonId, int dayIndex) {
        return em.createQuery(
                "select game from GameEntity game "
                        + "where game.season.id = :seasonId "
                        + "and game.dayIndex = :dayIndex "
                        + "and game.userCoached = false "
                        + "and game.homeScore is null",
                GameEntity.class
        )
                .setParameter("seasonId", seasonId)
                .setParameter("dayIndex", dayIndex)
                .getResultList();
    }
}
