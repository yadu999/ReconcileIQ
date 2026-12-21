
package com.reconcileiq.ledger.controller;

import com.reconcileiq.ledger.dto.CreateJournalRequest;
import com.reconcileiq.ledger.dto.JournalLineRequest;
import com.reconcileiq.ledger.entity.JournalEntry;
import com.reconcileiq.ledger.entity.JournalLine;
import com.reconcileiq.ledger.repository.JournalEntryRepository;
import com.reconcileiq.ledger.repository.JournalLineRepository;
import com.reconcileiq.ledger.service.JournalPostingService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger/journals")
public class JournalController {

    private final JournalPostingService postingService;
    private final JournalEntryRepository entryRepository;
    private final JournalLineRepository lineRepository;

    public JournalController(
            JournalPostingService postingService,
            JournalEntryRepository entryRepository,
            JournalLineRepository lineRepository) {
        this.postingService = postingService;
        this.entryRepository = entryRepository;
        this.lineRepository = lineRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntry createJournal(
            @RequestBody CreateJournalRequest request) {

        if (request.lines() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Journal lines are required"
            );
        }

        JournalEntry entry = new JournalEntry();
        entry.setBusinessAccountId(request.businessAccountId());
        entry.setEntryNumber(request.entryNumber());
        entry.setReferenceType(request.referenceType());
        entry.setReferenceId(request.referenceId());
        entry.setDescription(request.description());
        entry.setCurrency(request.currency());

        List<JournalLine> lines = request.lines().stream()
                .map(this::toJournalLine)
                .toList();

        return postingService.postJournal(entry, lines);
    }

    @GetMapping("/{id}")
    public JournalEntry getJournal(@PathVariable UUID id) {
        return entryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Journal entry not found"
                ));
    }

    @GetMapping("/{id}/lines")
    public List<JournalLine> getJournalLines(@PathVariable UUID id) {

        if (!entryRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Journal entry not found"
            );
        }

        return lineRepository.findByJournalEntryId(id);
    }

    private JournalLine toJournalLine(JournalLineRequest request) {
        JournalLine line = new JournalLine();
        line.setLedgerAccountId(request.ledgerAccountId());
        line.setDebitAmount(request.debitAmount());
        line.setCreditAmount(request.creditAmount());
        line.setDescription(request.description());
        return line;
    }
}
