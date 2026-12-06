package com.program.job;

import com.program.career.CareerEntity;
import com.program.coach.CoachEntity;
import com.program.team.TeamEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "jobs")
public class JobEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "coach_id")
    public CoachEntity coach;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "team_id")
    public TeamEntity team;

    @Column(name = "start_year", nullable = false)
    public int startYear;

    @Column(name = "end_year")
    public Integer endYear;

    @Column(nullable = false)
    public int security;
}
