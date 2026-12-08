package com.program.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<EventEntity, UUID> {
    Optional<EventEntity> findFirstBySeason_IdAndStatusOrderBySeqAsc(UUID seasonId, String status);

    List<EventEntity> findBySeason_IdAndDayIndexAndStatusOrderBySeqAsc(UUID seasonId, int dayIndex, String status);

    Optional<EventEntity> findFirstBySeason_IdOrderByDayIndexDesc(UUID seasonId);
}
