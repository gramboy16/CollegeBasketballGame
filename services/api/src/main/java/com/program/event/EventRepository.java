package com.program.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<EventEntity, UUID> {
    Optional<EventEntity> findFirstBySeason_IdAndStatusOrderBySeqAsc(UUID seasonId, String status);
}
