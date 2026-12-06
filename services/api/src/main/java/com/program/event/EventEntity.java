package com.program.event;

import com.program.career.CareerEntity;
import com.program.game.GameEntity;
import com.program.season.SeasonEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "events")
public class EventEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "season_id")
    public SeasonEntity season;

    @Column(nullable = false)
    public int seq;

    @Column(nullable = false)
    public String kind;

    @Column(nullable = false)
    public String status;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "game_id")
    public GameEntity game;

    @Column(name = "day_index", nullable = false)
    public int dayIndex;
}
