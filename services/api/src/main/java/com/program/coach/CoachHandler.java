package com.program.coach;

import com.program.career.CareerEntity;
import com.program.sim.Balance;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CoachHandler {

    private final CoachRepository coaches;
    private final EntityManager em;

    public CoachHandler(CoachRepository coaches, EntityManager em) {
        this.coaches = coaches;
        this.em = em;
    }

    public CoachEntity hire(CareerEntity career, String name, String focus) {
        CoachEntity coach = new CoachEntity();
        coach.id = UUID.randomUUID();
        coach.career = career;
        coach.name = name;
        coach.focus = focus;
        coach.reputation = Balance.REPUTATION_START;
        em.persist(coach);
        return coach;
    }

    public CoachEntity requireByCareer(UUID careerId) {
        return coaches.findByCareer_Id(careerId).orElseThrow();
    }
}
