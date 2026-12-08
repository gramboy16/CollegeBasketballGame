package com.program.team;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.command.CommandRunner;
import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.sim.FloorPlan;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class RotationMatrixSaver {

    private final CareerHandler careerHandler;
    private final CommandRunner commandRunner;
    private final PlayerHandler playerHandler;
    private final RotationHandler rotationHandler;

    public RotationMatrixSaver(
            CareerHandler careerHandler,
            CommandRunner commandRunner,
            PlayerHandler playerHandler,
            RotationHandler rotationHandler
    ) {
        this.careerHandler = careerHandler;
        this.commandRunner = commandRunner;
        this.playerHandler = playerHandler;
        this.rotationHandler = rotationHandler;
    }

    public RotationMatrix get(String sub, UUID careerId) {
        CareerEntity career = careerHandler.requireOwned(sub, careerId);
        List<PlayerEntity> roster = playerHandler.roster(career.currentSeason.userTeam.id);
        FloorPlan plan = rotationHandler.ensure(career.currentSeason.userTeam, roster);
        return matrix(career, plan);
    }

    public RotationMatrix save(String sub, UUID careerId, String key, RotationMatrixRequest request) {
        return commandRunner.once(
                key,
                "saveRotationMatrix",
                careerId,
                trimmed -> saveBody(sub, careerId, trimmed, request),
                trimmed -> commandRunner.loadForCareer(careerId, trimmed, RotationMatrix.class)
        );
    }

    private RotationMatrix saveBody(String sub, UUID careerId, String key, RotationMatrixRequest request) {
        CareerEntity career = careerHandler.requireOwned(sub, careerId);
        var existing = commandRunner.findByUser(career.user.id, key);
        if (existing.isPresent() && commandRunner.isDone(existing.get())) {
            return commandRunner.body(existing.get(), RotationMatrix.class);
        }
        if (career.version != request.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "version_conflict", "The career changed. Refresh and try again.");
        }
        List<PlayerEntity> roster = playerHandler.roster(career.currentSeason.userTeam.id);
        FloorPlan plan = plan(roster, request);
        rotationHandler.replace(career.currentSeason.userTeam, roster, plan);
        RotationMatrix response = matrix(career, plan);
        commandRunner.store(career.user, career, key, response);
        return response;
    }

    private FloorPlan plan(List<PlayerEntity> roster, RotationMatrixRequest request) {
        Set<UUID> ids = new HashSet<>();
        for (PlayerEntity player : roster) {
            ids.add(player.id);
        }
        List<List<String>> regulation = new ArrayList<>();
        for (List<UUID> segment : request.regulation()) {
            regulation.add(lineup(ids, segment));
        }
        try {
            return new FloorPlan(regulation, lineup(ids, request.overtime()), lineup(ids, request.garbage()));
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "rotation_matrix", "Each segment needs five different players from the roster.");
        }
    }

    private List<String> lineup(Set<UUID> roster, List<UUID> players) {
        if (players.size() != FloorPlan.ON_FLOOR || new HashSet<>(players).size() != FloorPlan.ON_FLOOR) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "rotation_matrix", "Each segment needs five different players from the roster.");
        }
        List<String> lineup = new ArrayList<>();
        for (UUID id : players) {
            if (!roster.contains(id)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "roster_mismatch", "That player is not on this roster.");
            }
            lineup.add(id.toString());
        }
        return lineup;
    }

    private RotationMatrix matrix(CareerEntity career, FloorPlan plan) {
        return new RotationMatrix(
                career.id,
                career.version,
                FloorPlan.SEGMENT_MINUTES,
                uuids(plan.regulation()),
                uuidLine(plan.overtime()),
                uuidLine(plan.garbage())
        );
    }

    private List<List<UUID>> uuids(List<List<String>> segments) {
        List<List<UUID>> regulation = new ArrayList<>();
        for (List<String> segment : segments) {
            regulation.add(uuidLine(segment));
        }
        return regulation;
    }

    private List<UUID> uuidLine(List<String> lineup) {
        return lineup.stream().map(UUID::fromString).toList();
    }
}
