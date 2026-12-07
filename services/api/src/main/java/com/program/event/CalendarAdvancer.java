package com.program.event;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.career.CareerSummarizer;
import com.program.career.Office;
import com.program.command.CommandRunner;
import com.program.game.GameEntity;
import com.program.game.GameRunner;
import com.program.game.SlateRunner;
import com.program.season.SeasonEntity;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CalendarAdvancer {

    private final CareerHandler careerHandler;
    private final CareerSummarizer careerSummarizer;
    private final CommandRunner commandRunner;
    private final EventHandler eventHandler;
    private final GameRunner gameRunner;
    private final SlateRunner slateRunner;

    public CalendarAdvancer(
            CareerHandler careerHandler,
            CareerSummarizer careerSummarizer,
            CommandRunner commandRunner,
            EventHandler eventHandler,
            GameRunner gameRunner,
            SlateRunner slateRunner
    ) {
        this.careerHandler = careerHandler;
        this.careerSummarizer = careerSummarizer;
        this.commandRunner = commandRunner;
        this.eventHandler = eventHandler;
        this.gameRunner = gameRunner;
        this.slateRunner = slateRunner;
    }

    public Office advance(String sub, UUID careerId, long version, String key) {
        return commandRunner.once(
                key,
                "continue",
                careerId,
                trimmed -> advanceBody(sub, careerId, version, trimmed),
                trimmed -> commandRunner.loadForCareer(careerId, trimmed, Office.class)
        );
    }

    private Office advanceBody(String sub, UUID careerId, long version, String key) {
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
        SeasonEntity season = career.currentSeason;
        EventEntity event = eventHandler.requirePending(season.id);
        GameEntity game = event.game;
        if ("PREP".equals(event.kind)) {
            eventHandler.finish(event);
        } else if ("GAME".equals(event.kind)) {
            gameRunner.play(career, season, game);
            eventHandler.finish(event);
        } else if ("SLATE".equals(event.kind)) {
            slateRunner.play(career, season, event);
            eventHandler.finish(event);
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST, "not_ready", "That event is not on the calendar yet.");
        }

        Office response = careerSummarizer.of(career);
        commandRunner.complete(careerId, key, response);
        return response;
    }
}
