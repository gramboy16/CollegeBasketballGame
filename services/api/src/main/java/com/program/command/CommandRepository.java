package com.program.command;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CommandRepository extends JpaRepository<CommandEntity, UUID> {
    Optional<CommandEntity> findByUser_IdAndIdempotencyKey(UUID userId, String idempotencyKey);

    Optional<CommandEntity> findByCareer_IdAndIdempotencyKey(UUID careerId, String idempotencyKey);
}
