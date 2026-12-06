package com.program.coach;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CoachRepository extends JpaRepository<CoachEntity, UUID> {
    Optional<CoachEntity> findByCareer_Id(UUID careerId);
}
