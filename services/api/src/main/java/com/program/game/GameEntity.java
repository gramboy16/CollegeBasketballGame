package com.program.game;

import com.program.career.CareerEntity;
import com.program.season.SeasonEntity;
import com.program.team.TeamEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "games")
public class GameEntity {

    @Id
    public UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "career_id")
    public CareerEntity career;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "season_id")
    public SeasonEntity season;

    @Column(name = "day_index", nullable = false)
    public int dayIndex;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "home_team_id")
    public TeamEntity homeTeam;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "away_team_id")
    public TeamEntity awayTeam;

    @Column(name = "home_score")
    public Integer homeScore;

    @Column(name = "away_score")
    public Integer awayScore;

    @Column(name = "counts_in_standings", nullable = false)
    public boolean countsInStandings;

    @Column(name = "user_coached", nullable = false)
    public boolean userCoached;

    public String engine;

    @Column(nullable = false)
    public long seed;

    @JdbcTypeCode(SqlTypes.JSON)
    public String highlights;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "opponent_box")
    public String opponentBox;
}
