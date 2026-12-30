package com.brasper.platform.treasury.domain.model.commands;

/** Deactivates ({@code active = false}) or reactivates a bank account. */
public record ChangeBankAccountStatusCommand(Long bankAccountId, boolean active) {
}
