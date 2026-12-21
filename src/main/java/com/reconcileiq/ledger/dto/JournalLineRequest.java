
package com.reconcileiq.ledger.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record JournalLineRequest(
        UUID ledgerAccountId,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        String description
) {}
