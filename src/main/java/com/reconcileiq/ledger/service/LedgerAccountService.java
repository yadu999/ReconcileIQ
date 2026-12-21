
package com.reconcileiq.ledger.service;

import com.reconcileiq.ledger.entity.LedgerAccount;
import com.reconcileiq.ledger.repository.LedgerAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class LedgerAccountService {

    private final LedgerAccountRepository repository;

    public LedgerAccountService(LedgerAccountRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<LedgerAccount> getAccounts(UUID businessAccountId) {
        return repository.findByBusinessAccountId(businessAccountId);
    }

    @Transactional(readOnly = true)
    public LedgerAccount getAccount(UUID businessAccountId, String accountCode) {
        return repository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId,
                        accountCode
                )
                .orElseThrow(() ->
                        new IllegalArgumentException("Ledger account not found")
                );
    }
}
