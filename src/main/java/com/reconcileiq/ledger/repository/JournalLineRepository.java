
package com.reconcileiq.ledger.repository;

import com.reconcileiq.ledger.entity.JournalLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JournalLineRepository
        extends JpaRepository<JournalLine, UUID> {

    List<JournalLine> findByJournalEntryId(UUID journalEntryId);

    List<JournalLine> findByBusinessAccountIdAndJournalEntryId(
            UUID businessAccountId,
            UUID journalEntryId
    );
}
