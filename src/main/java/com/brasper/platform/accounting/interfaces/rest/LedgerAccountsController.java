package com.brasper.platform.accounting.interfaces.rest;
import com.brasper.platform.accounting.application.commandservices.LedgerCommandService;
import com.brasper.platform.accounting.application.queryservices.LedgerQueryService;
import com.brasper.platform.accounting.domain.model.commands.ChangeLedgerAccountStatusCommand;
import com.brasper.platform.accounting.domain.model.commands.CreateLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.commands.RenameLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.valueobjects.AccountCode;
import com.brasper.platform.accounting.interfaces.rest.resources.*;
import com.brasper.platform.accounting.interfaces.rest.transform.*;
import com.brasper.platform.shared.domain.model.valueobjects.Period;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ledger-accounts")
public class LedgerAccountsController {
    private static final String READ = "hasAnyRole('ADMIN','ACCOUNTING','MANAGEMENT')";
    private final LedgerCommandService commands;
    private final LedgerQueryService queries;
    private final MessageSource messages;
    public LedgerAccountsController(LedgerCommandService commands, LedgerQueryService queries, MessageSource messages) {
        this.commands = commands; this.queries = queries; this.messages = messages;
    }
    @PostMapping @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTING')")
    public ResponseEntity<?> create(@Valid @RequestBody CreateLedgerAccountResource resource) {
        return commands.handle(new CreateLedgerAccountCommand(new AccountCode(resource.code()), resource.name(), resource.type()))
                .<ResponseEntity<?>>fold(account -> ResponseEntity.created(URI.create("/api/v1/ledger-accounts/" + account.getId()))
                        .body(LedgerResourceAssembler.toResource(account)), failure -> LedgerFailureResponseAssembler.toResponse(failure, messages));
    }
    @PutMapping("/{id}") @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTING')")
    public ResponseEntity<?> rename(@PathVariable Long id, @Valid @RequestBody RenameLedgerAccountResource resource) {
        return commands.handle(new RenameLedgerAccountCommand(id, resource.name())).<ResponseEntity<?>>fold(
                account -> ResponseEntity.ok(LedgerResourceAssembler.toResource(account)),
                failure -> LedgerFailureResponseAssembler.toResponse(failure, messages));
    }
    /** Not the system accounts; deactivated, the account keeps its history but takes no new entries. */
    @PostMapping("/{id}/deactivate") @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTING')")
    public ResponseEntity<?> deactivate(@PathVariable Long id) {
        return changeStatus(id, false);
    }
    @PostMapping("/{id}/reactivate") @PreAuthorize("hasAnyRole('ADMIN','ACCOUNTING')")
    public ResponseEntity<?> reactivate(@PathVariable Long id) {
        return changeStatus(id, true);
    }
    private ResponseEntity<?> changeStatus(Long id, boolean active) {
        return commands.handle(new ChangeLedgerAccountStatusCommand(id, active)).<ResponseEntity<?>>fold(
                account -> ResponseEntity.ok(LedgerResourceAssembler.toResource(account)),
                failure -> LedgerFailureResponseAssembler.toResponse(failure, messages));
    }
    /** {@code ?active=true} only the active ones (the pickers), {@code false} only the inactive ones, none: all. */
    @GetMapping @PreAuthorize(READ)
    public ResponseEntity<?> list(@RequestParam(required = false) Boolean active) {
        return ResponseEntity.ok(queries.findAllAccounts(active).stream().map(LedgerResourceAssembler::toResource).toList());
    }
    @GetMapping("/trial-balance") @PreAuthorize(READ)
    public ResponseEntity<?> trialBalance(@RequestParam int year, @RequestParam int month) {
        return ResponseEntity.ok(LedgerResourceAssembler.toResource(queries.trialBalance(new Period(year, month))));
    }
}
