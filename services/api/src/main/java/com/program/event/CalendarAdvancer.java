package com.program.event;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.career.CareerSummarizer;
import com.program.career.Office;
import com.program.command.CommandRunner;
import com.program.game.GameHandler;
import com.program.game.GameRunner;
import com.program.game.SlateRunner;
import com.program.season.SeasonEntity;
import com.program.season.SeasonHandler;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Optional;
import java.util.UUID;

@Service
public class CalendarAdvancer {

    private final CareerHandler careerHandler;
    private final CareerSummarizer careerSummarizer;
    private final CommandRunner commandRunner;
    private final EventHandler eventHandler;
    private final GameHandler gameHandler;
    private final GameRunner gameRunner;
    private final SeasonHandler seasonHandler;
    private final SlateRunner slateRunner;

    public CalendarAdvancer(
            CareerHandler careerHandler,
            CareerSummarizer careerSummarizer,
            CommandRunner commandRunner,
            EventHandler eventHandler,
            GameHandler gameHandler,
            GameRunner gameRunner,
            SeasonHandler seasonHandler,
            SlateRunner slateRunner
    ) {
        this.careerHandler = careerHandler;
        this.careerSummarizer = careerSummarizer;
        this.commandRunner = commandRunner;
        this.eventHandler = eventHandler;
        this.gameHandler = gameHandler;
        this.gameRunner = gameRunner;
        this.seasonHandler = seasonHandler;
        this.slateRunner = slateRunner;
    }

    public Office sim(String sub, UUID careerId, long version, SimSpan span, String key) {
        return commandRunner.once(
                key,
                "sim",
                careerId,
                trimmed -> simBody(sub, careerId, version, span, trimmed),
                trimmed -> commandRunner.loadForCareer(careerId, trimmed, Office.class)
        );
    }

    private Office simBody(String sub, UUID careerId, long version, SimSpan span, String key) {
        CareerEntity career = careerHandler.requireOwned(sub, careerId);
        var existing = commandRunner.findByCareer(careerId, key);
        if (existing.isPresent() && commandRunner.isDone(existing.get())) {
            return commandRunner.body(existing.get(), Office.class);
        }
        commandRunner.claim(career.user, career, key);

        int updated = careerHandler.bumpVersion(careerId, version);
        if (updated == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "version_conflict", "The career changed. Refresh and try again.");
        }

        career = careerHandler.reload(careerId);
        walk(career, career.currentSeason, span);

        Office response = careerSummarizer.of(career);
        commandRunner.complete(careerId, key, response);
        return response;
    }

    private void walk(CareerEntity career, SeasonEntity season, SimSpan span) {
        int today = season.currentDay;
        int target = targetDay(season, today, span);
        boolean stopBeforeTip = span == SimSpan.NEXT_GAME && target >= today;
        for (int day = today; day <= target; day++) {
            if (stopBeforeTip && day == target) {
                seasonHandler.setCurrentDay(season, day);
                return;
            }
            resolve(career, season, day);
            seasonHandler.setCurrentDay(season, day + 1);
        }
    }

    private int targetDay(SeasonEntity season, int today, SimSpan span) {
        return switch (span) {
            case DAY -> today;
            case WEEK -> today + 6;
            case MONTH -> endOfMonth(season.opensOn, today);
            case YEAR -> lastScheduledDay(season.id).orElse(today - 1);
            case NEXT_GAME -> gameHandler.nextUnplayedUserGame(season.id, today)
                    .map(game -> game.dayIndex)
                    .orElse(today - 1);
        };
    }

    private static int endOfMonth(LocalDate opensOn, int today) {
        LocalDate date = opensOn.plusDays(today);
        LocalDate end = date.with(TemporalAdjusters.lastDayOfMonth());
        return today + (int) ChronoUnit.DAYS.between(date, end);
    }

    private Optional<Integer> lastScheduledDay(UUID seasonId) {
        Optional<Integer> events = eventHandler.lastDay(seasonId);
        Optional<Integer> games = gameHandler.lastDay(seasonId);
        if (events.isEmpty()) {
            return games;
        }
        if (games.isEmpty()) {
            return events;
        }
        return Optional.of(Math.max(events.get(), games.get()));
    }

    private void resolve(CareerEntity career, SeasonEntity season, int day) {
        for (EventEntity event : eventHandler.pendingOn(season.id, day)) {
            if ("PREP".equals(event.kind)) {
                eventHandler.finish(event);
            } else if ("GAME".equals(event.kind)) {
                gameRunner.play(career, season, event.game);
                eventHandler.finish(event);
            } else if ("SLATE".equals(event.kind)) {
                slateRunner.play(career, season, event);
                eventHandler.finish(event);
            } else {
                throw new ApiException(HttpStatus.BAD_REQUEST, "not_ready", "That event is not on the calendar yet.");
            }
        }
    }
}
