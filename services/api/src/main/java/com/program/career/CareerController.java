package com.program.career;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CareerController {

    private final CareerCreator careerCreator;
    private final CareerSummarizer careerSummarizer;

    public CareerController(CareerCreator careerCreator, CareerSummarizer careerSummarizer) {
        this.careerCreator = careerCreator;
        this.careerSummarizer = careerSummarizer;
    }

    @PostMapping("/careers")
    public Office create(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateCareerRequest request,
            Authentication authentication
    ) {
        return careerCreator.open(authentication.getName(), key, request);
    }

    @GetMapping("/careers/current")
    public CurrentCareer current(Authentication authentication) {
        return careerSummarizer.current(authentication.getName());
    }

    @GetMapping("/careers/{id}")
    public Office get(@PathVariable UUID id, Authentication authentication) {
        return careerSummarizer.get(authentication.getName(), id);
    }
}
