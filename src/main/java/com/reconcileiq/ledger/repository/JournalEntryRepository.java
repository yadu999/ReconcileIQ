
package com.reconcileiq.ledger.repository;

import com.reconcileiq.ledger.entity.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JournalEntryRepository
        extends JpaRepository<JournalEntry, UUID> {

    List<JournalEntry> findByBusinessAccountId(UUID businessAccountId);

    Optional<JournalEntry> findByBusinessAccountIdAndEntryNumber(
            UUID businessAccountId,
            String entryNumber
    );

    boolean existsByBusinessAccountIdAndEntryNumber(
            UUID businessAccountId,
            String entryNumber
    );

    boolean existsByBusinessAccountIdAndReferenceTypeAndReferenceId(
            UUID businessAccountId,
            String referenceType,
            UUID referenceId
    );
}
