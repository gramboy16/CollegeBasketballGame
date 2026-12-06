package com.program.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlayerGameStatsRepository extends JpaRepository<PlayerGameStatsEntity, UUID> {
    List<PlayerGameStatsEntity> findByGame_Id(UUID gameId);
}
