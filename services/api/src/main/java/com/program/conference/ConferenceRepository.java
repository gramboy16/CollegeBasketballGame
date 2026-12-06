package com.program.conference;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ConferenceRepository extends JpaRepository<ConferenceEntity, UUID> {
}
