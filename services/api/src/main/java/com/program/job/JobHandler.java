package com.program.job;

import com.program.career.CareerEntity;
import com.program.coach.CoachEntity;
import com.program.sim.Balance;
import com.program.team.TeamEntity;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class JobHandler {

    private final JobRepository jobs;
    private final EntityManager em;

    public JobHandler(JobRepository jobs, EntityManager em) {
        this.jobs = jobs;
        this.em = em;
    }

    public JobEntity appoint(CareerEntity career, CoachEntity coach, TeamEntity team) {
        JobEntity job = new JobEntity();
        job.id = UUID.randomUUID();
        job.career = career;
        job.coach = coach;
        job.team = team;
        job.startYear = Balance.OPENING_SEASON_YEAR;
        job.security = Balance.JOB_SECURITY_START;
        em.persist(job);
        return job;
    }

    public JobEntity requireOpen(UUID careerId) {
        return jobs.findByCareer_IdAndEndYearIsNull(careerId).orElseThrow();
    }
}
