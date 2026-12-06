package com.program.team;

import com.program.career.Office;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TeamPlanController {

    private final GamePlanSaver gamePlanSaver;

    public TeamPlanController(GamePlanSaver gamePlanSaver) {
        this.gamePlanSaver = gamePlanSaver;
    }

    @PutMapping("/careers/{id}/game-plan")
    public Office gamePlan(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody GamePlanRequest request,
            Authentication authentication
    ) {
        return gamePlanSaver.save(authentication.getName(), id, key, request);
    }
}
