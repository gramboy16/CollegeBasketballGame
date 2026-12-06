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

    public RosterController(RosterReader rosterReader, MinutesSaver minutesSaver) {
        this.rosterReader = rosterReader;
        this.minutesSaver = minutesSaver;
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
}
