package com.program.web;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class ProfileGuard implements ApplicationRunner {

    private final Environment environment;

    public ProfileGuard(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean local = environment.matchesProfiles("local");
        boolean prod = environment.matchesProfiles("prod");
        if (local == prod) {
            throw new IllegalStateException("Start the service with exactly one of the local or prod profiles.");
        }
    }
}
