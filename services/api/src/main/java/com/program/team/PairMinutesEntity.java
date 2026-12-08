package com.program.team;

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
@Table(name = "pair_minutes")
public class PairMinutesEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "season_id")
    public SeasonEntity season;

    @Column(name = "player_low", nullable = false)
    public UUID playerLow;

    @Column(name = "player_high", nullable = false)
    public UUID playerHigh;

    @Column(nullable = false)
    public int minutes;
}
