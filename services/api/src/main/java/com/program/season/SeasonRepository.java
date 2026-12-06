package com.program.season;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SeasonRepository extends JpaRepository<SeasonEntity, UUID> {
}
