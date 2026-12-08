package com.program.team;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PairMinutesRepository extends JpaRepository<PairMinutesEntity, UUID> {

    Optional<PairMinutesEntity> findBySeason_IdAndPlayerLowAndPlayerHigh(UUID seasonId, UUID playerLow, UUID playerHigh);

    @Query("""
            select row from PairMinutesEntity row
            where row.season.id = :seasonId
              and row.playerLow in :playerIds
              and row.playerHigh in :playerIds
            """)
    List<PairMinutesEntity> findAmong(@Param("seasonId") UUID seasonId, @Param("playerIds") Collection<UUID> playerIds);
}
