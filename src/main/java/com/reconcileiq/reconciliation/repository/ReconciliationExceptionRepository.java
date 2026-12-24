
package com.reconcileiq.reconciliation.repository;

import com.reconcileiq.reconciliation.entity.ReconciliationException;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationExceptionRepository
        extends JpaRepository<ReconciliationException, UUID> {

    List<ReconciliationException> findByBusinessAccountId(
            UUID businessAccountId);

    List<ReconciliationException> findByBusinessAccountIdOrderByCreatedAtDesc(
            UUID businessAccountId);

    List<ReconciliationException> findByReconciliationRunId(
            UUID reconciliationRunId);

    List<ReconciliationException> findByBusinessAccountIdAndStatus(
            UUID businessAccountId,
            String status);

    List<ReconciliationException> findByBusinessAccountIdAndStatusOrderByCreatedAtDesc(
            UUID businessAccountId,
            String status);

    Optional<ReconciliationException> findByIdAndBusinessAccountId(
            UUID id,
            UUID businessAccountId);

    boolean existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
            UUID businessAccountId,
            UUID paymentId,
            String exceptionType,
            List<String> statuses
    );
}
