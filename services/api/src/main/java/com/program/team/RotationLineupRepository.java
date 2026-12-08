package com.program.team;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RotationLineupRepository extends JpaRepository<RotationLineupEntity, UUID> {

    List<RotationLineupEntity> findByTeam_IdOrderByKindAscSegmentAsc(UUID teamId);

    void deleteByTeam_Id(UUID teamId);
}
