package com.program.career;

import com.program.coach.CoachHandler;
import com.program.command.CommandRunner;
import com.program.job.JobHandler;
import com.program.player.PlayerHandler;
import com.program.season.SeasonInstantiator;
import com.program.team.ConferenceInstantiator;
import com.program.team.TeamEntity;
import com.program.user.UserEntity;
import com.program.user.UserHandler;
import com.program.web.ApiException;
import com.program.schools.School;
import com.program.schools.SchoolReader;
import com.program.schools.Schools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class CareerCreator {

    private static final Logger log = LoggerFactory.getLogger(CareerCreator.class);

    private final UserHandler userHandler;
    private final CareerHandler careerHandler;
    private final CommandRunner commandRunner;
    private final CareerSummarizer careerSummarizer;
    private final CoachHandler coachHandler;
    private final JobHandler jobHandler;
    private final SeasonInstantiator seasonInstantiator;
    private final ConferenceInstantiator conferenceInstantiator;
    private final SchoolReader schoolReader;
    private final PlayerHandler playerHandler;

    public CareerCreator(
            UserHandler userHandler,
            CareerHandler careerHandler,
            CommandRunner commandRunner,
            CareerSummarizer careerSummarizer,
            CoachHandler coachHandler,
            JobHandler jobHandler,
            SeasonInstantiator seasonInstantiator,
            ConferenceInstantiator conferenceInstantiator,
            SchoolReader schoolReader,
            PlayerHandler playerHandler
    ) {
        this.userHandler = userHandler;
        this.careerHandler = careerHandler;
        this.commandRunner = commandRunner;
        this.careerSummarizer = careerSummarizer;
        this.coachHandler = coachHandler;
        this.jobHandler = jobHandler;
        this.seasonInstantiator = seasonInstantiator;
        this.conferenceInstantiator = conferenceInstantiator;
        this.schoolReader = schoolReader;
        this.playerHandler = playerHandler;
    }

    public Office open(String sub, String key, CreateCareerRequest request) {
        return commandRunner.once(
                key,
                "createCareer",
                null,
                trimmed -> openBody(sub, trimmed, request),
                trimmed -> commandRunner.loadForUser(sub, trimmed, Office.class)
        );
    }

    private Office openBody(String sub, String key, CreateCareerRequest request) {
        UserEntity user = userHandler.requireBySub(sub);
        user = userHandler.lock(user.id);
        var existing = commandRunner.findByUser(user.id, key);
        if (existing.isPresent() && commandRunner.isDone(existing.get())) {
            return commandRunner.body(existing.get(), Office.class);
        }
        if (careerHandler.findByUserId(user.id).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "career_exists", "You already have a career.");
        }
        Schools schools = schoolReader.builtIn();
        School chosen = schools.require(request.programId().trim());

        CareerEntity career = careerHandler.create(user);
        var coach = coachHandler.hire(career, request.coachName().trim(), request.focus().name());
        var conferenceTeams = conferenceInstantiator.instantiate(career, schools, chosen.id());
        TeamEntity userTeam = conferenceTeams.stream()
                .filter(team -> team.userControlled)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("user team was not created"));
        jobHandler.appoint(career, coach, userTeam);

        School opponentSchool = schools.opponentAfter(userTeam.programId);
        TeamEntity opponent = conferenceTeams.stream()
                .filter(team -> team.programId.equals(opponentSchool.id()))
                .findFirst()
                .orElseThrow();
        seasonInstantiator.open(career, userTeam, opponent);
        playerHandler.stock(career, userTeam);

        Office response = careerSummarizer.of(career);
        commandRunner.store(user, career, key, response);
        log.info("careerId={} command=createCareer", career.id);
        return response;
    }
}
