package com.program.event;

import com.program.career.CareerEntity;
import com.program.game.GameEntity;
import com.program.season.SeasonEntity;
import com.program.web.ApiException;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class EventHandler {

    private final EventRepository events;
    private final EntityManager em;

    public EventHandler(EventRepository events, EntityManager em) {
        this.events = events;
        this.em = em;
    }

    public EventEntity add(CareerEntity career, SeasonEntity season, GameEntity game, int seq, String kind) {
        return save(career, season, game, seq, kind, game.dayIndex);
    }

    public EventEntity add(CareerEntity career, SeasonEntity season, int seq, int dayIndex, String kind) {
        return save(career, season, null, seq, kind, dayIndex);
    }

    private EventEntity save(
            CareerEntity career,
            SeasonEntity season,
            GameEntity game,
            int seq,
            String kind,
            int dayIndex
    ) {
        EventEntity event = new EventEntity();
        event.id = UUID.randomUUID();
        event.career = career;
        event.season = season;
        event.seq = seq;
        event.kind = kind;
        event.status = "PENDING";
        event.game = game;
        event.dayIndex = dayIndex;
        em.persist(event);
        return event;
    }

    public EventEntity requirePending(UUID seasonId) {
        return events.findFirstBySeason_IdAndStatusOrderBySeqAsc(seasonId, "PENDING")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "nothing_to_continue",
                        "There is no event left on the calendar."
                ));
    }

    public EventEntity findPending(UUID seasonId) {
        return events.findFirstBySeason_IdAndStatusOrderBySeqAsc(seasonId, "PENDING").orElse(null);
    }

    public void finish(EventEntity event) {
        event.status = "DONE";
    }
}
