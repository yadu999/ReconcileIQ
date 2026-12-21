
package com.reconcileiq.ledger.dto;

import java.util.List;
import java.util.UUID;

public record CreateJournalRequest(
        UUID businessAccountId,
        String entryNumber,
        String referenceType,
        UUID referenceId,
        String description,
        String currency,
        List<JournalLineRequest> lines
) {}
