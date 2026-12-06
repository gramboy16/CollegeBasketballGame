package com.program.team;

import com.program.career.CareerEntity;
import com.program.conference.ConferenceEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class TeamHandler {

    private final EntityManager em;

    public TeamHandler(EntityManager em) {
        this.em = em;
    }

    public TeamEntity create(
            CareerEntity career,
            ConferenceEntity conference,
            String programId,
            String name,
            int prestige,
            int nilBudget,
            int strengthRating,
            boolean userControlled,
            String pace,
            String shotProfile,
            String defense
    ) {
        TeamEntity team = new TeamEntity();
        team.id = UUID.randomUUID();
        team.career = career;
        team.conference = conference;
        team.programId = programId;
        team.name = name;
        team.prestige = prestige;
        team.nilBudget = nilBudget;
        team.strengthRating = strengthRating;
        team.userControlled = userControlled;
        team.pace = pace;
        team.shotProfile = shotProfile;
        team.defense = defense;
        em.persist(team);
        return team;
    }

    public void savePlan(TeamEntity team, String pace, String shotProfile, String defense) {
        team.pace = pace;
        team.shotProfile = shotProfile;
        team.defense = defense;
    }
}
