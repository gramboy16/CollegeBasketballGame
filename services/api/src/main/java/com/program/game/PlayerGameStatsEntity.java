package com.program.game;

import com.program.career.CareerEntity;
import com.program.player.PlayerEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "player_game_stats")
public class PlayerGameStatsEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "game_id")
    public GameEntity game;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "player_id")
    public PlayerEntity player;

    @Column(nullable = false)
    public int minutes;

    @Column(nullable = false)
    public int points;

    @Column(nullable = false)
    public int rebounds;

    @Column(nullable = false)
    public int assists;

    @Column(nullable = false)
    public int steals;

    @Column(nullable = false)
    public int blocks;

    @Column(nullable = false)
    public int turnovers;

    @Column(nullable = false)
    public int fgm;

    @Column(nullable = false)
    public int fga;

    @Column(nullable = false)
    public int tpm;

    @Column(nullable = false)
    public int tpa;

    @Column(nullable = false)
    public int ftm;

    @Column(nullable = false)
    public int fta;
}
