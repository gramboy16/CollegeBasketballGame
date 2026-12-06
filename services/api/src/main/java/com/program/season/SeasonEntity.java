package com.program.season;

import com.program.career.CareerEntity;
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
@Table(name = "seasons")
public class SeasonEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @Column(nullable = false)
    public int year;

    @Column(nullable = false)
    public String phase;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_team_id")
    public TeamEntity userTeam;
}
