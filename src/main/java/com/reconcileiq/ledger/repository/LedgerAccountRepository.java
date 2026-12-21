
package com.reconcileiq.ledger.repository;

import com.reconcileiq.ledger.entity.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LedgerAccountRepository
        extends JpaRepository<LedgerAccount, UUID> {

    List<LedgerAccount> findByBusinessAccountId(UUID businessAccountId);

    Optional<LedgerAccount> findByBusinessAccountIdAndAccountCode(
            UUID businessAccountId,
            String accountCode
    );

    boolean existsByBusinessAccountIdAndAccountCode(
            UUID businessAccountId,
            String accountCode
    );
}
