package com.program.team;

import com.program.career.CareerEntity;
import com.program.conference.ConferenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "teams")
public class TeamEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "conference_id")
    public ConferenceEntity conference;

    @Column(nullable = false)
    public String name;

    @Column(name = "program_id", nullable = false)
    public String programId;

    @Column(nullable = false)
    public int prestige;

    @Column(name = "nil_budget", nullable = false)
    public int nilBudget;

    @Column(name = "strength_rating", nullable = false)
    public int strengthRating;

    @Column(name = "user_controlled", nullable = false)
    public boolean userControlled;

    @Column(nullable = false)
    public String pace;

    @Column(name = "shot_profile", nullable = false)
    public String shotProfile;

    @Column(nullable = false)
    public String defense;
}
