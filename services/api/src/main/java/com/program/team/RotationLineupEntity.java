package com.program.team;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "rotation_lineups")
public class RotationLineupEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "team_id")
    public TeamEntity team;

    @Column(nullable = false)
    public String kind;

    @Column(nullable = false)
    public int segment;

    @Column(name = "player_1", nullable = false)
    public UUID player1;

    @Column(name = "player_2", nullable = false)
    public UUID player2;

    @Column(name = "player_3", nullable = false)
    public UUID player3;

    @Column(name = "player_4", nullable = false)
    public UUID player4;

    @Column(name = "player_5", nullable = false)
    public UUID player5;
}
