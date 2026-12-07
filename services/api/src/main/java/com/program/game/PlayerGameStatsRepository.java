package com.program.game;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlayerGameStatsRepository extends JpaRepository<PlayerGameStatsEntity, UUID> {
    List<PlayerGameStatsEntity> findByGame_Id(UUID gameId);

    @Query("""
            select line from PlayerGameStatsEntity line
            where line.career.id = :careerId
              and line.game.countsInStandings = true
              and line.game.homeScore is not null
            """)
    List<PlayerGameStatsEntity> findCountingLines(@Param("careerId") UUID careerId);
}
