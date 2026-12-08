package com.program.player;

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
@Table(name = "players")
public class PlayerEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id")
    public TeamEntity team;

    @Column(nullable = false)
    public int slot;

    @Column(nullable = false)
    public String name;

    @Column(nullable = false)
    public String position;

    @Column(name = "class_year", nullable = false)
    public String classYear;

    @Column(nullable = false)
    public String hometown;

    @Column(nullable = false)
    public String state;

    @Column(nullable = false)
    public int height;

    @Column(nullable = false)
    public int weight;

    @Column(nullable = false)
    public int wingspan;

    /** Empty when the player fell outside the ranked range. A lower number is a higher rank. */
    @Column(name = "recruiting_rank")
    public Integer recruitingRank;

    @Column(nullable = false)
    public int finishing;

    @Column(nullable = false)
    public int midrange;

    @Column(name = "three_rating", nullable = false)
    public int threeRating;

    @Column(nullable = false)
    public int playmaking;

    @Column(nullable = false)
    public int handle;

    @Column(nullable = false)
    public int rebound;

    @Column(name = "perimeter_defense", nullable = false)
    public int perimeterDefense;

    @Column(name = "interior_defense", nullable = false)
    public int interiorDefense;

    @Column(nullable = false)
    public int stamina;

    @Column(nullable = false)
    public int iq;

    @Column(nullable = false)
    public int potential;

    @Column(nullable = false)
    public int morale;

    @Column(nullable = false)
    public int minutes;

    @Column(name = "chart_position")
    public String chartPosition;

    @Column(name = "chart_string")
    public Integer chartString;

    @Column(nullable = false)
    public String origin;

    @Column(name = "departure_reason")
    public String departureReason;
}
