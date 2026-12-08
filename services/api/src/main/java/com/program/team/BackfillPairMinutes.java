package com.program.team;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class BackfillPairMinutes implements ApplicationRunner {

    private final PairMinutesHandler pairMinutesHandler;

    public BackfillPairMinutes(PairMinutesHandler pairMinutesHandler) {
        this.pairMinutesHandler = pairMinutesHandler;
    }

    @Override
    public void run(ApplicationArguments args) {
        pairMinutesHandler.backfillIfEmpty();
    }
}
