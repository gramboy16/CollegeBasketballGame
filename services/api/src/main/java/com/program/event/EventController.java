package com.program.event;

import com.program.career.Office;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class EventController {

    private final CalendarAdvancer calendarAdvancer;

    public EventController(CalendarAdvancer calendarAdvancer) {
        this.calendarAdvancer = calendarAdvancer;
    }

    @PostMapping("/careers/{id}/sim")
    public Office sim(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody SimRequest request,
            Authentication authentication
    ) {
        return calendarAdvancer.sim(authentication.getName(), id, request.version(), request.span(), key);
    }
}
