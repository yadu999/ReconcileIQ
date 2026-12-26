
package com.reconcileiq.ledger.service;

import com.reconcileiq.ledger.entity.JournalEntry;
import com.reconcileiq.ledger.entity.JournalLine;
import com.reconcileiq.ledger.entity.LedgerAccount;
import com.reconcileiq.ledger.repository.JournalEntryRepository;
import com.reconcileiq.ledger.repository.JournalLineRepository;
import com.reconcileiq.ledger.repository.LedgerAccountRepository;
import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.settlement.entity.RazorpaySettlement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JournalPostingServiceTest {

    @Mock
    private JournalEntryRepository entryRepository;

    @Mock
    private JournalLineRepository lineRepository;

    @Mock
    private LedgerAccountRepository accountRepository;

    @InjectMocks
    private JournalPostingService journalPostingService;

    private UUID businessAccountId;
    private UUID journalEntryId;

    @BeforeEach
    void setUp() {
        businessAccountId = UUID.randomUUID();
        journalEntryId = UUID.randomUUID();
    }

    // --------------------------------------------------
    // TEST 1: Successful captured payment journal
    // --------------------------------------------------

    @Test
    void shouldPostCapturedPaymentSuccessfully() {

        UUID paymentId = UUID.randomUUID();

        UUID clearingAccountId = UUID.randomUUID();
        UUID revenueAccountId = UUID.randomUUID();

        LedgerAccount clearingAccount =
                createValidAccount(clearingAccountId);

        LedgerAccount revenueAccount =
                createValidAccount(revenueAccountId);

        stubEntrySave();

        Payment payment = mock(Payment.class);

        when(payment.getId()).thenReturn(paymentId);
        when(payment.getBusinessAccountId())
                .thenReturn(businessAccountId);
        when(payment.getStatus()).thenReturn("CAPTURED");
        when(payment.getAmount())
                .thenReturn(new BigDecimal("500.00"));
        when(payment.getCurrency()).thenReturn("INR");
        when(payment.getRazorpayPaymentId())
                .thenReturn("pay_test_123");

        when(entryRepository
                .existsByBusinessAccountIdAndReferenceTypeAndReferenceId(
                        businessAccountId,
                        "PAYMENT",
                        paymentId
                ))
                .thenReturn(false);

        when(accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId, "1010"))
                .thenReturn(Optional.of(clearingAccount));

        when(accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId, "4000"))
                .thenReturn(Optional.of(revenueAccount));

        stubAccountLookup(clearingAccount);
        stubAccountLookup(revenueAccount);

        journalPostingService.postCapturedPayment(payment);

        ArgumentCaptor<JournalEntry> entryCaptor =
                ArgumentCaptor.forClass(JournalEntry.class);

        verify(entryRepository, times(2))
                .save(entryCaptor.capture());

        JournalEntry createdEntry =
                entryCaptor.getAllValues().get(0);

        assertEquals(businessAccountId,
                createdEntry.getBusinessAccountId());

        assertEquals("PAYMENT",
                createdEntry.getReferenceType());

        assertEquals(paymentId,
                createdEntry.getReferenceId());

        assertEquals("RP-PAY-" + paymentId,
                createdEntry.getEntryNumber());

        assertEquals("INR", createdEntry.getCurrency());

        ArgumentCaptor<JournalLine> lineCaptor =
                ArgumentCaptor.forClass(JournalLine.class);

        verify(lineRepository, times(2))
                .save(lineCaptor.capture());

        List<JournalLine> lines = lineCaptor.getAllValues();

        assertMoneyEquals("500.00",
                lines.get(0).getDebitAmount());

        assertMoneyEquals("0.00",
                lines.get(0).getCreditAmount());

        assertMoneyEquals("0.00",
                lines.get(1).getDebitAmount());

        assertMoneyEquals("500.00",
                lines.get(1).getCreditAmount());

        assertEquals(journalEntryId,
                lines.get(0).getJournalEntryId());

        assertEquals(journalEntryId,
                lines.get(1).getJournalEntryId());
    }

    // --------------------------------------------------
    // TEST 2: Duplicate payment journal prevention
    // --------------------------------------------------

    @Test
    void shouldNotCreateDuplicatePaymentJournal() {

        UUID paymentId = UUID.randomUUID();

        Payment payment = mock(Payment.class);

        when(payment.getId()).thenReturn(paymentId);
        when(payment.getBusinessAccountId())
                .thenReturn(businessAccountId);
        when(payment.getStatus()).thenReturn("CAPTURED");
        when(payment.getAmount())
                .thenReturn(new BigDecimal("500.00"));

        when(entryRepository
                .existsByBusinessAccountIdAndReferenceTypeAndReferenceId(
                        businessAccountId,
                        "PAYMENT",
                        paymentId
                ))
                .thenReturn(true);

        assertDoesNotThrow(() ->
                journalPostingService.postCapturedPayment(payment)
        );

        verify(entryRepository, never())
                .save(any(JournalEntry.class));

        verify(lineRepository, never())
                .save(any(JournalLine.class));

        verify(accountRepository, never())
                .findByBusinessAccountIdAndAccountCode(
                        any(UUID.class), any(String.class)
                );
    }

    // --------------------------------------------------
    // TEST 3: Reject payment that is not captured
    // --------------------------------------------------

    @Test
    void shouldRejectPaymentThatIsNotCaptured() {

        Payment payment = mock(Payment.class);

        when(payment.getId()).thenReturn(UUID.randomUUID());
        when(payment.getStatus()).thenReturn("AUTHORIZED");

        assertThrows(
                IllegalArgumentException.class,
                () -> journalPostingService.postCapturedPayment(payment)
        );

        verify(entryRepository, never())
                .save(any(JournalEntry.class));
    }

    // --------------------------------------------------
    // TEST 4: Successful settlement journal
    // --------------------------------------------------

    @Test
    void shouldPostSettlementSuccessfully() {

        UUID settlementId = UUID.randomUUID();

        UUID bankAccountId = UUID.randomUUID();
        UUID clearingAccountId = UUID.randomUUID();
        UUID feeAccountId = UUID.randomUUID();

        LedgerAccount bankAccount =
                createValidAccount(bankAccountId);

        LedgerAccount clearingAccount =
                createValidAccount(clearingAccountId);

        LedgerAccount feeAccount =
                createValidAccount(feeAccountId);

        stubEntrySave();

        RazorpaySettlement settlement =
                mock(RazorpaySettlement.class);

        when(settlement.getId()).thenReturn(settlementId);
        when(settlement.getBusinessAccountId())
                .thenReturn(businessAccountId);
        when(settlement.getStatus()).thenReturn("RECEIVED");

        when(settlement.getGrossAmount())
                .thenReturn(new BigDecimal("1000.00"));

        when(settlement.getNetAmount())
                .thenReturn(new BigDecimal("970.00"));

        when(settlement.getFeeAmount())
                .thenReturn(new BigDecimal("25.00"));

        when(settlement.getTaxAmount())
                .thenReturn(new BigDecimal("5.00"));

        when(settlement.getCurrency()).thenReturn("INR");

        when(settlement.getRazorpaySettlementId())
                .thenReturn("set_test_123");

        when(entryRepository
                .existsByBusinessAccountIdAndReferenceTypeAndReferenceId(
                        businessAccountId,
                        "SETTLEMENT",
                        settlementId
                ))
                .thenReturn(false);

        when(accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId, "1000"))
                .thenReturn(Optional.of(bankAccount));

        when(accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId, "1010"))
                .thenReturn(Optional.of(clearingAccount));

        when(accountRepository
                .findByBusinessAccountIdAndAccountCode(
                        businessAccountId, "5000"))
                .thenReturn(Optional.of(feeAccount));

        stubAccountLookup(bankAccount);
        stubAccountLookup(clearingAccount);
        stubAccountLookup(feeAccount);

        journalPostingService.postSettlement(settlement);

        ArgumentCaptor<JournalEntry> entryCaptor =
                ArgumentCaptor.forClass(JournalEntry.class);

        verify(entryRepository, times(2))
                .save(entryCaptor.capture());

        JournalEntry createdEntry =
                entryCaptor.getAllValues().get(0);

        assertEquals("SETTLEMENT",
                createdEntry.getReferenceType());

        assertEquals(settlementId,
                createdEntry.getReferenceId());

        assertEquals("RP-SET-" + settlementId,
                createdEntry.getEntryNumber());

        ArgumentCaptor<JournalLine> lineCaptor =
                ArgumentCaptor.forClass(JournalLine.class);

        verify(lineRepository, times(3))
                .save(lineCaptor.capture());

        List<JournalLine> lines = lineCaptor.getAllValues();

        assertMoneyEquals("970.00",
                lines.get(0).getDebitAmount());

        assertMoneyEquals("30.00",
                lines.get(1).getDebitAmount());

        assertMoneyEquals("1000.00",
                lines.get(2).getCreditAmount());
    }

    // --------------------------------------------------
    // TEST 5: Reject unbalanced journal
    // --------------------------------------------------

    @Test
    void shouldRejectUnbalancedJournal() {

        UUID accountOneId = UUID.randomUUID();
        UUID accountTwoId = UUID.randomUUID();

        LedgerAccount accountOne =
                createValidAccount(accountOneId);

        LedgerAccount accountTwo =
                createValidAccount(accountTwoId);

        when(entryRepository
                .existsByBusinessAccountIdAndEntryNumber(
                        businessAccountId, "TEST-001"))
                .thenReturn(false);

        stubAccountLookup(accountOne);
        stubAccountLookup(accountTwo);

        JournalEntry entry = createEntry("TEST-001");

        JournalLine debitLine =
                createLine(accountOneId, "500.00", "0.00");

        JournalLine creditLine =
                createLine(accountTwoId, "0.00", "400.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> journalPostingService.postJournal(
                        entry,
                        List.of(debitLine, creditLine)
                )
        );

        verify(entryRepository, never())
                .save(any(JournalEntry.class));

        verify(lineRepository, never())
                .save(any(JournalLine.class));
    }

    // --------------------------------------------------
    // TEST 6: Reject inactive ledger account
    // --------------------------------------------------

    @Test
    void shouldRejectInactiveLedgerAccount() {

        UUID inactiveAccountId = UUID.randomUUID();

        LedgerAccount inactiveAccount = mock(LedgerAccount.class);
        when(inactiveAccount.getId()).thenReturn(inactiveAccountId);
        when(inactiveAccount.isActive()).thenReturn(false);

        when(accountRepository.findById(inactiveAccountId))
        .thenReturn(Optional.of(inactiveAccount));

        stubAccountLookup(inactiveAccount);

        JournalEntry entry = createEntry("TEST-002");

        JournalLine debitLine =
                createLine(inactiveAccountId, "500.00", "0.00");

        JournalLine creditLine =
                createLine(UUID.randomUUID(), "0.00", "500.00");

        assertThrows(
                IllegalArgumentException.class,
                () -> journalPostingService.postJournal(
                        entry,
                        List.of(debitLine, creditLine)
                )
        );

        verify(entryRepository, never())
                .save(any(JournalEntry.class));
    }

    // --------------------------------------------------
    // HELPER METHODS
    // --------------------------------------------------

    private void stubEntrySave() {

        JournalEntry savedEntry = mock(JournalEntry.class);

        when(savedEntry.getId()).thenReturn(journalEntryId);

        when(entryRepository.save(any(JournalEntry.class)))
                .thenReturn(savedEntry);
    }

    private LedgerAccount createValidAccount(UUID id) {

        LedgerAccount account = mock(LedgerAccount.class);

        when(account.getId()).thenReturn(id);

        when(account.isActive()).thenReturn(true);

        when(account.getBusinessAccountId())
                .thenReturn(businessAccountId);

        when(account.getCurrency()).thenReturn("INR");

        return account;
    }

    private void stubAccountLookup(LedgerAccount account) {

        when(accountRepository.findById(account.getId()))
                .thenReturn(Optional.of(account));
    }

    private JournalEntry createEntry(String entryNumber) {

        JournalEntry entry = new JournalEntry();

        entry.setBusinessAccountId(businessAccountId);
        entry.setEntryNumber(entryNumber);
        entry.setReferenceType("TEST");
        entry.setCurrency("INR");

        return entry;
    }

    private JournalLine createLine(
            UUID accountId,
            String debit,
            String credit) {

        JournalLine line = new JournalLine();

        line.setLedgerAccountId(accountId);
        line.setDebitAmount(new BigDecimal(debit));
        line.setCreditAmount(new BigDecimal(credit));

        return line;
    }

    private void assertMoneyEquals(
            String expected,
            BigDecimal actual) {

        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Expected " + expected + " but got " + actual
        );
    }
}
