package com.program.game;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GameRepository extends JpaRepository<GameEntity, UUID> {

    List<GameEntity> findByCareer_IdAndCountsInStandingsTrueAndHomeScoreIsNotNull(UUID careerId);

    Optional<GameEntity> findFirstBySeason_IdAndUserCoachedTrueAndHomeScoreIsNotNullOrderByDayIndexDesc(UUID seasonId);

    List<GameEntity> findByCareer_IdAndHomeScoreIsNotNullOrderByDayIndexAscIdAsc(UUID careerId);
}
