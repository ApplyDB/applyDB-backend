package com.applyDB.module.application.repository;

import com.applyDB.module.application.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID>, ApplicationSearchRepository {

    Optional<Application> findByIdAndUserId(UUID id, UUID userId);

    List<Application> findAllByUserIdOrderByAppIndexDesc(UUID userId);

    /**
     * Atomically hands out the next per-user index. The row lock is held until the
     * surrounding transaction ends, so concurrent creates for one user are serialized.
     */
    @Query(value = """
            INSERT INTO application_counters (user_id, last_index)
            VALUES (:userId, 1)
            ON CONFLICT (user_id) DO UPDATE
                SET last_index = application_counters.last_index + 1
            RETURNING last_index
            """, nativeQuery = true)
    int nextIndex(@Param("userId") UUID userId);

    @Query("""
            select new com.applyDB.module.application.repository.StatusCount(a.status, count(a))
            from Application a
            where a.userId = :userId
            group by a.status
            """)
    List<StatusCount> countGroupedByStatus(@Param("userId") UUID userId);
}