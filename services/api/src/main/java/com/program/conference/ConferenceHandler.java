package com.program.conference;

import com.program.career.CareerEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class ConferenceHandler {

    private final EntityManager em;

    public ConferenceHandler(EntityManager em) {
        this.em = em;
    }

    public ConferenceEntity create(CareerEntity career, String name) {
        ConferenceEntity conference = new ConferenceEntity();
        conference.id = UUID.randomUUID();
        conference.career = career;
        conference.name = name;
        em.persist(conference);
        return conference;
    }
}
