package com.applyDB.module.file.repository;

import com.applyDB.module.file.entity.FileStatus;
import com.applyDB.module.file.entity.StoredFile;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StoredFileRepository extends JpaRepository<StoredFile, UUID> {

    Optional<StoredFile> findByIdAndUserId(UUID id, UUID userId);

    List<StoredFile> findAllByIdInAndUserId(Collection<UUID> ids, UUID userId);

    List<StoredFile> findAllByApplicationIdAndStatus(UUID applicationId, FileStatus status);

    /** Locks the rows, so two requests cannot attach the same file at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from StoredFile f where f.id in :ids and f.userId = :userId")
    List<StoredFile> lockAllByIdAndUserId(@Param("ids") Collection<UUID> ids, @Param("userId") UUID userId);

    /** Files waiting for deletion, never-attached uploads that are too old, and attached files whose application is gone. */
    @Query("""
            select f from StoredFile f
            where f.status = com.applyDB.module.file.entity.FileStatus.DELETING
               or (f.status = com.applyDB.module.file.entity.FileStatus.PENDING and f.createdAt < :cutoff)
               or (f.status = com.applyDB.module.file.entity.FileStatus.ATTACHED and f.applicationId is null)
            order by f.createdAt
            """)
    List<StoredFile> findCleanupCandidates(@Param("cutoff") Instant cutoff, Pageable pageable);
}