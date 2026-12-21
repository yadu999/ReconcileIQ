
package com.reconcileiq.reconciliation.repository;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRun, UUID> {

    List<ReconciliationRun> findByBusinessAccountIdOrderByCreatedAtDesc(
            UUID businessAccountId);
}
