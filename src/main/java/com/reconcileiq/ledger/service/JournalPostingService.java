
package com.reconcileiq.ledger.service;

import com.reconcileiq.ledger.entity.*;
import com.reconcileiq.ledger.repository.*;
import com.reconcileiq.payment.entity.Payment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class JournalPostingService {

    private final JournalEntryRepository entryRepository;
    private final JournalLineRepository lineRepository;
    private final LedgerAccountRepository accountRepository;

    public JournalPostingService(
            JournalEntryRepository entryRepository,
            JournalLineRepository lineRepository,
            LedgerAccountRepository accountRepository) {

        this.entryRepository = entryRepository;
        this.lineRepository = lineRepository;
        this.accountRepository = accountRepository;
    }

    // Existing journal posting method
    @Transactional
    public JournalEntry postJournal(
            JournalEntry entry,
            List<JournalLine> lines) {

        if (lines == null || lines.size() < 2) {
            throw new IllegalArgumentException(
                    "A journal must contain at least two lines"
            );
        }

        if (entry.getBusinessAccountId() == null) {
            throw new IllegalArgumentException(
                    "Business account is required"
            );
        }

        if (entry.getEntryNumber() == null
                || entry.getEntryNumber().isBlank()) {
            throw new IllegalArgumentException(
                    "Entry number is required"
            );
        }

        if (entry.getCurrency() == null
                || !entry.getCurrency().matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "A valid three-letter currency is required"
            );
        }

        if (entryRepository.existsByBusinessAccountIdAndEntryNumber(
                entry.getBusinessAccountId(),
                entry.getEntryNumber())) {

            throw new IllegalArgumentException(
                    "Journal entry number already exists"
            );
        }

        BigDecimal totalDebits = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;

        int lineNumber = 1;

        for (JournalLine line : lines) {

            if (line.getLedgerAccountId() == null) {
                throw new IllegalArgumentException(
                        "Ledger account is required for every line"
                );
            }

            BigDecimal debit = line.getDebitAmount();
            BigDecimal credit = line.getCreditAmount();

            if (debit == null || credit == null
                    || debit.signum() < 0
                    || credit.signum() < 0) {

                throw new IllegalArgumentException(
                        "Debit and credit must be non-negative"
                );
            }

            boolean hasDebit = debit.signum() > 0;
            boolean hasCredit = credit.signum() > 0;

            if (hasDebit == hasCredit) {
                throw new IllegalArgumentException(
                        "Each line must contain either a debit or credit"
                );
            }

            LedgerAccount account = accountRepository
                    .findById(line.getLedgerAccountId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Ledger account not found"
                            )
                    );

            if (!account.isActive()
                    || !account.getBusinessAccountId().equals(
                            entry.getBusinessAccountId())) {

                throw new IllegalArgumentException(
                        "Invalid or inactive ledger account"
                );
            }

            if (!account.getCurrency().equals(entry.getCurrency())) {
                throw new IllegalArgumentException(
                        "Journal and ledger account currencies must match"
                );
            }

            line.setBusinessAccountId(entry.getBusinessAccountId());
            line.setLineNumber(lineNumber++);

            totalDebits = totalDebits.add(debit);
            totalCredits = totalCredits.add(credit);
        }

        if (totalDebits.compareTo(totalCredits) != 0) {
            throw new IllegalArgumentException(
                    "Unbalanced journal: debits must equal credits"
            );
        }

        entry.setStatus(JournalStatus.DRAFT);

        JournalEntry savedEntry = entryRepository.save(entry);

        for (JournalLine line : lines) {
            line.setJournalEntryId(savedEntry.getId());
            lineRepository.save(line);
        }

        savedEntry.setStatus(JournalStatus.POSTED);

        return entryRepository.save(savedEntry);
    }

    // Automatically post captured Razorpay payments
    @Transactional
    public void postCapturedPayment(Payment payment) {

        if (payment == null || payment.getId() == null) {
            throw new IllegalArgumentException(
                    "Payment is required"
            );
        }

        if (!"CAPTURED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException(
                    "Only captured payments can be posted"
            );
        }

        if (payment.getBusinessAccountId() == null) {
            throw new IllegalArgumentException(
                    "Payment business account is required"
            );
        }

        if (payment.getAmount() == null
                || payment.getAmount().signum() <= 0) {

            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        UUID businessAccountId = payment.getBusinessAccountId();

        // Check whether this payment has already been posted.
        boolean alreadyPosted = entryRepository
                .existsByBusinessAccountIdAndReferenceTypeAndReferenceId(
                        businessAccountId,
                        "PAYMENT",
                        payment.getId()
                );

        if (alreadyPosted) {
            return;
        }

        // Get Razorpay Clearing account (1010).
        LedgerAccount clearingAccount = accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId,
                        "1010"
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Razorpay Clearing account (1010) not found"
                ));

        // Get Sales Revenue account (4000).
        LedgerAccount revenueAccount = accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId,
                        "4000"
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Sales Revenue account (4000) not found"
                ));

        // Create journal entry.
        JournalEntry entry = new JournalEntry();

        entry.setBusinessAccountId(businessAccountId);
        entry.setEntryNumber("RP-PAY-" + payment.getId());
        entry.setReferenceType("PAYMENT");
        entry.setReferenceId(payment.getId());

        entry.setDescription(
                "Automatic journal posting for Razorpay payment "
                        + payment.getRazorpayPaymentId()
        );

        entry.setCurrency(payment.getCurrency());

        // Debit Razorpay Clearing.
        JournalLine debitLine = new JournalLine();

        debitLine.setLedgerAccountId(clearingAccount.getId());
        debitLine.setDebitAmount(payment.getAmount());
        debitLine.setCreditAmount(BigDecimal.ZERO);
        debitLine.setDescription(
                "Razorpay payment received"
        );

        // Credit Sales Revenue.
        JournalLine creditLine = new JournalLine();

        creditLine.setLedgerAccountId(revenueAccount.getId());
        creditLine.setDebitAmount(BigDecimal.ZERO);
        creditLine.setCreditAmount(payment.getAmount());
        creditLine.setDescription(
                "Revenue from captured payment"
        );

        // Validate and post the balanced journal.
        postJournal(
                entry,
                List.of(debitLine, creditLine)
        );
    }
}
