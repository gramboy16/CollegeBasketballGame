package com.program.team;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class RosterController {

    private final RosterReader rosterReader;
    private final MinutesSaver minutesSaver;
    private final RotationMatrixSaver rotationMatrixSaver;

    public RosterController(RosterReader rosterReader, MinutesSaver minutesSaver, RotationMatrixSaver rotationMatrixSaver) {
        this.rosterReader = rosterReader;
        this.minutesSaver = minutesSaver;
        this.rotationMatrixSaver = rotationMatrixSaver;
    }

    @GetMapping("/careers/{id}/roster")
    public Roster get(@PathVariable UUID id, Authentication authentication) {
        return rosterReader.get(authentication.getName(), id);
    }

    @PutMapping("/careers/{id}/rotation")
    public Roster rotation(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody RotationRequest request,
            Authentication authentication
    ) {
        return minutesSaver.save(authentication.getName(), id, key, request);
    }

    @GetMapping("/careers/{id}/rotation-matrix")
    public RotationMatrix rotationMatrix(@PathVariable UUID id, Authentication authentication) {
        return rotationMatrixSaver.get(authentication.getName(), id);
    }

    @PutMapping("/careers/{id}/rotation-matrix")
    public RotationMatrix saveRotationMatrix(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody RotationMatrixRequest request,
            Authentication authentication
    ) {
        return rotationMatrixSaver.save(authentication.getName(), id, key, request);
    }
}
