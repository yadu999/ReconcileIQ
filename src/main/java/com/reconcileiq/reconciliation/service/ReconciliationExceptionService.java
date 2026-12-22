
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.entity.ReconciliationException;
import com.reconcileiq.reconciliation.repository.ReconciliationExceptionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReconciliationExceptionService {

    private static final Set<String> VALID_STATUSES = Set.of(
            "OPEN",
            "INVESTIGATING",
            "RESOLVED",
            "IGNORED"
    );

    private final ReconciliationExceptionRepository exceptionRepository;

    public ReconciliationExceptionService(
            ReconciliationExceptionRepository exceptionRepository) {
        this.exceptionRepository = exceptionRepository;
    }

    @Transactional(readOnly = true)
    public List<ReconciliationException> getExceptions(
            UUID businessAccountId,
            String status) {

        if (status == null || status.isBlank()) {
            return exceptionRepository
                    .findByBusinessAccountIdOrderByCreatedAtDesc(
                            businessAccountId);
        }

        String normalizedStatus = status.trim().toUpperCase();

        validateStatus(normalizedStatus);

        return exceptionRepository
                .findByBusinessAccountIdAndStatusOrderByCreatedAtDesc(
                        businessAccountId,
                        normalizedStatus);
    }

    @Transactional(readOnly = true)
    public ReconciliationException getException(
            UUID businessAccountId,
            UUID exceptionId) {

        return exceptionRepository
                .findByIdAndBusinessAccountId(
                        exceptionId,
                        businessAccountId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reconciliation exception not found"));
    }

    @Transactional
    public ReconciliationException updateStatus(
            UUID businessAccountId,
            UUID exceptionId,
            String newStatus) {

        if (newStatus == null || newStatus.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Exception status is required");
        }

        String normalizedStatus = newStatus.trim().toUpperCase();

        validateStatus(normalizedStatus);

        ReconciliationException exception = getException(
                businessAccountId,
                exceptionId);

        exception.setStatus(normalizedStatus);

        if ("RESOLVED".equals(normalizedStatus)) {
            exception.setResolvedAt(OffsetDateTime.now());
        } else {
            exception.setResolvedAt(null);
        }

        return exceptionRepository.save(exception);
    }

    private void validateStatus(String status) {

        if (!VALID_STATUSES.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status. Allowed values: "
                            + VALID_STATUSES);
        }
    }
}
