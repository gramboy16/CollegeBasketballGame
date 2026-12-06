package com.program.team;

import com.program.career.CareerEntity;
import com.program.conference.ConferenceEntity;
import com.program.conference.ConferenceHandler;
import com.program.sim.Balance;
import com.program.sim.GamePlan;
import com.program.schools.School;
import com.program.schools.SchoolConference;
import com.program.schools.Schools;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ConferenceInstantiator {

    private final ConferenceHandler conferenceHandler;
    private final TeamHandler teamHandler;

    public ConferenceInstantiator(ConferenceHandler conferenceHandler, TeamHandler teamHandler) {
        this.conferenceHandler = conferenceHandler;
        this.teamHandler = teamHandler;
    }

    public List<TeamEntity> instantiate(CareerEntity career, Schools schools, String programId) {
        SchoolConference sourceConference = schools.conferenceOf(programId);
        ConferenceEntity conference = conferenceHandler.create(career, sourceConference.name());
        List<TeamEntity> created = new ArrayList<>();
        GamePlan openingPlan = GamePlan.balanced();
        for (School source : sourceConference.schools()) {
            created.add(teamHandler.create(
                    career,
                    conference,
                    source.id(),
                    source.name(),
                    source.prestige(),
                    Balance.nilBudget(source.prestige()),
                    Balance.ratingCenter(source.prestige()),
                    source.id().equals(programId),
                    openingPlan.pace().name(),
                    openingPlan.shotProfile().name(),
                    openingPlan.defense().name()
            ));
        }
        return created;
    }
}
