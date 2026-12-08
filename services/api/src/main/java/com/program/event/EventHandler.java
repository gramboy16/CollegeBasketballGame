package com.program.event;

import com.program.career.CareerEntity;
import com.program.game.GameEntity;
import com.program.season.SeasonEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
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

    public EventEntity findPending(UUID seasonId) {
        return events.findFirstBySeason_IdAndStatusOrderBySeqAsc(seasonId, "PENDING").orElse(null);
    }

    public List<EventEntity> pendingOn(UUID seasonId, int dayIndex) {
        List<EventEntity> pending = new ArrayList<>(
                events.findBySeason_IdAndDayIndexAndStatusOrderBySeqAsc(seasonId, dayIndex, "PENDING")
        );
        pending.sort(Comparator.comparingInt(EventHandler::kindRank).thenComparingInt(event -> event.seq));
        return pending;
    }

    public Optional<Integer> lastDay(UUID seasonId) {
        return events.findFirstBySeason_IdOrderByDayIndexDesc(seasonId).map(event -> event.dayIndex);
    }

    private static int kindRank(EventEntity event) {
        return switch (event.kind) {
            case "PREP" -> 0;
            case "GAME" -> 1;
            case "SLATE" -> 2;
            default -> 3;
        };
    }

    public void finish(EventEntity event) {
        event.status = "DONE";
    }
}
