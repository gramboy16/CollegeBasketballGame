package com.program.team;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.career.CareerSummarizer;
import com.program.career.Office;
import com.program.command.CommandRunner;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class GamePlanSaver {

    private final CareerHandler careerHandler;
    private final CareerSummarizer careerSummarizer;
    private final CommandRunner commandRunner;
    private final TeamHandler teamHandler;

    public GamePlanSaver(CareerHandler careerHandler, CareerSummarizer careerSummarizer, CommandRunner commandRunner, TeamHandler teamHandler) {
        this.careerHandler = careerHandler;
        this.careerSummarizer = careerSummarizer;
        this.commandRunner = commandRunner;
        this.teamHandler = teamHandler;
    }

    public Office save(String sub, UUID careerId, String key, GamePlanRequest request) {
        return commandRunner.once(
                key,
                "saveGamePlan",
                careerId,
                trimmed -> saveBody(sub, careerId, trimmed, request),
                trimmed -> commandRunner.loadForCareer(careerId, trimmed, Office.class)
        );
    }

    private Office saveBody(String sub, UUID careerId, String key, GamePlanRequest request) {
        CareerEntity career = careerHandler.requireOwned(sub, careerId);
        Optional<Office> finished = finishedOffice(career, key);
        if (finished.isPresent()) {
            return finished.get();
        }
        requireCurrentVersion(career, request.version());
        writePlan(career, request);
        return storeOffice(career, key);
    }

    private Optional<Office> finishedOffice(CareerEntity career, String key) {
        var existing = commandRunner.findByUser(career.user.id, key);
        if (existing.isPresent() && commandRunner.isDone(existing.get())) {
            return Optional.of(commandRunner.body(existing.get(), Office.class));
        }
        return Optional.empty();
    }

    private void requireCurrentVersion(CareerEntity career, long version) {
        if (career.version != version) {
            throw new ApiException(HttpStatus.CONFLICT, "version_conflict", "The career changed. Refresh and try again.");
        }
    }

    private void writePlan(CareerEntity career, GamePlanRequest request) {
        teamHandler.savePlan(
                career.currentSeason.userTeam,
                request.pace().name(),
                request.shotProfile().name(),
                request.defense().name()
        );
    }

    private Office storeOffice(CareerEntity career, String key) {
        Office response = careerSummarizer.of(career);
        commandRunner.store(career.user, career, key, response);
        return response;
    }
}
