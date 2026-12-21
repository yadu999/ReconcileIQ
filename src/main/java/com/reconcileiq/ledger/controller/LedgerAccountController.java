
package com.reconcileiq.ledger.controller;

import com.reconcileiq.ledger.entity.LedgerAccount;
import com.reconcileiq.ledger.service.LedgerAccountInitializer;
import com.reconcileiq.ledger.service.LedgerAccountService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger/accounts")
public class LedgerAccountController {

    private final LedgerAccountInitializer initializer;
    private final LedgerAccountService accountService;

    public LedgerAccountController(
            LedgerAccountInitializer initializer,
            LedgerAccountService accountService) {
        this.initializer = initializer;
        this.accountService = accountService;
    }

    @PostMapping("/{businessAccountId}/initialize")
    @ResponseStatus(HttpStatus.CREATED)
    public String initializeAccounts(
            @PathVariable UUID businessAccountId) {

        try {
            initializer.initializeAccounts(businessAccountId);
            return "Ledger accounts initialized successfully";
        } catch (Exception exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Could not initialize ledger accounts"
            );
        }
    }

    @GetMapping("/{businessAccountId}")
    public List<LedgerAccount> getAccounts(
            @PathVariable UUID businessAccountId) {

        return accountService.getAccounts(businessAccountId);
    }
}
