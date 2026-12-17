package com.brasper.platform.accounting.domain.model.commands;

/** Deactivates ({@code active = false}) or reactivates a ledger account. */
public record ChangeLedgerAccountStatusCommand(Long ledgerAccountId, boolean active) {
}
