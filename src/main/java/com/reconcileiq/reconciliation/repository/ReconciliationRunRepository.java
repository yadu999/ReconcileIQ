
package com.reconcileiq.reconciliation.repository;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRun, UUID> {

    List<ReconciliationRun> findByBusinessAccountIdOrderByCreatedAtDesc(
            UUID businessAccountId);

    Optional<ReconciliationRun> findByBusinessAccountIdAndId(
            UUID businessAccountId,
            UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM ReconciliationRun r
            WHERE r.businessAccountId = :businessAccountId
              AND r.id = :runId
            """)
    Optional<ReconciliationRun> findForUpdate(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runId") UUID runId);
}
