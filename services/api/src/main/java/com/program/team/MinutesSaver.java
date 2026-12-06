package com.program.team;

import com.program.career.CareerEntity;
import com.program.career.CareerHandler;
import com.program.command.CommandRunner;
import com.program.player.PlayerEntity;
import com.program.player.PlayerHandler;
import com.program.sim.Balance;
import com.program.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MinutesSaver {

    private final CareerHandler careerHandler;
    private final CommandRunner commandRunner;
    private final PlayerHandler playerHandler;
    private final RosterReader rosterReader;

    public MinutesSaver(CareerHandler careerHandler, CommandRunner commandRunner, PlayerHandler playerHandler, RosterReader rosterReader) {
        this.careerHandler = careerHandler;
        this.commandRunner = commandRunner;
        this.playerHandler = playerHandler;
        this.rosterReader = rosterReader;
    }

    public Roster save(String sub, UUID careerId, String key, RotationRequest request) {
        return commandRunner.once(
                key,
                "saveRotation",
                careerId,
                trimmed -> saveBody(sub, careerId, trimmed, request),
                trimmed -> commandRunner.loadForCareer(careerId, trimmed, Roster.class)
        );
    }

    private Roster saveBody(String sub, UUID careerId, String key, RotationRequest request) {
        CareerEntity career = careerHandler.requireOwned(sub, careerId);
        var existing = commandRunner.findByUser(career.user.id, key);
        if (existing.isPresent() && commandRunner.isDone(existing.get())) {
            return commandRunner.body(existing.get(), Roster.class);
        }
        if (career.version != request.version()) {
            throw new ApiException(HttpStatus.CONFLICT, "version_conflict", "The career changed. Refresh and try again.");
        }
        List<PlayerEntity> roster = playerHandler.roster(career.currentSeason.userTeam.id);
        applyMinutes(roster, request.players());
        Roster response = rosterReader.of(career);
        commandRunner.store(career.user, career, key, response);
        return response;
    }

    private void applyMinutes(List<PlayerEntity> roster, List<RotationRequest.Assignment> assignments) {
        requireEveryPlayerOnce(roster, assignments);
        requireMinuteTotal(assignments);
        writeMinutes(roster, assignments);
    }

    private void requireEveryPlayerOnce(List<PlayerEntity> roster, List<RotationRequest.Assignment> assignments) {
        if (assignments.size() != roster.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "roster_mismatch", "Send a minute total for every player on the roster.");
        }
        Set<UUID> seen = new HashSet<>();
        for (RotationRequest.Assignment assignment : assignments) {
            if (!seen.add(assignment.playerId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "roster_mismatch", "Each player is listed once.");
            }
        }
    }

    private void requireMinuteTotal(List<RotationRequest.Assignment> assignments) {
        int sum = 0;
        for (RotationRequest.Assignment assignment : assignments) {
            if (assignment.minutes() > Balance.MAX_PLAYER_MINUTES) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "minutes_total", "A player can play at most 40 minutes.");
            }
            sum += assignment.minutes();
        }
        if (sum != Balance.MINUTES_TOTAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "minutes_total", "Minutes must sum to 200.");
        }
    }

    private void writeMinutes(List<PlayerEntity> roster, List<RotationRequest.Assignment> assignments) {
        Map<UUID, PlayerEntity> byId = roster.stream().collect(Collectors.toMap(player -> player.id, Function.identity()));
        for (RotationRequest.Assignment assignment : assignments) {
            PlayerEntity player = byId.get(assignment.playerId());
            if (player == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "roster_mismatch", "That player is not on this roster.");
            }
            playerHandler.assignMinutes(player, assignment.minutes());
        }
    }
}
