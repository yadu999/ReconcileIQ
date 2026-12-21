
package com.reconcileiq.ledger.service;

import com.reconcileiq.ledger.entity.AccountType;
import com.reconcileiq.ledger.entity.LedgerAccount;
import com.reconcileiq.ledger.repository.LedgerAccountRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class LedgerAccountInitializer {

    private final LedgerAccountRepository repository;

    public LedgerAccountInitializer(LedgerAccountRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void initializeAccounts(UUID businessAccountId) {

        createAccount(businessAccountId, "1000", "Bank Account", AccountType.ASSET);
        createAccount(businessAccountId, "1010", "Razorpay Clearing", AccountType.ASSET);
        createAccount(businessAccountId, "1100", "Customer Receivables", AccountType.ASSET);

        createAccount(businessAccountId, "2000", "Accounts Payable", AccountType.LIABILITY);
        createAccount(businessAccountId, "2100", "Razorpay Fees Payable", AccountType.LIABILITY);

        createAccount(businessAccountId, "3000", "Owner's Equity", AccountType.EQUITY);

        createAccount(businessAccountId, "4000", "Sales Revenue", AccountType.REVENUE);

        createAccount(businessAccountId, "5000", "Payment Processing Fees", AccountType.EXPENSE);
        createAccount(businessAccountId, "5100", "Refund Expenses", AccountType.EXPENSE);
    }

    private void createAccount(
            UUID businessAccountId,
            String code,
            String name,
            AccountType type) {

        if (repository.existsByBusinessAccountIdAndAccountCode(businessAccountId, code)) {
            return;
        }

        LedgerAccount account = new LedgerAccount();

        account.setBusinessAccountId(businessAccountId);
        account.setAccountCode(code);
        account.setAccountName(name);
        account.setAccountType(type);
        account.setCurrency("INR");
        account.setActive(true);

        repository.save(account);
    }
}
