package com.program.career;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CareerRepository extends JpaRepository<CareerEntity, UUID> {

    Optional<CareerEntity> findByUser_CognitoSub(String cognitoSub);

    Optional<CareerEntity> findByUser_Id(UUID userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update CareerEntity c set c.version = c.version + 1 where c.id = :id and c.version = :version")
    int bumpVersion(@Param("id") UUID id, @Param("version") long version);
}
