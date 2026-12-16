package com.brasper.platform.accounting.domain.model.commands;

/** Only the name changes: the code and type drive the automatic entries and the reports. */
public record RenameLedgerAccountCommand(Long ledgerAccountId, String name) {
}
