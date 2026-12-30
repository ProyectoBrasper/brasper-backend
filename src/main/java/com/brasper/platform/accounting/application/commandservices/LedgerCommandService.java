package com.brasper.platform.accounting.application.commandservices;

import com.brasper.platform.accounting.domain.model.aggregates.JournalEntry;
import com.brasper.platform.accounting.domain.model.aggregates.LedgerAccount;
import com.brasper.platform.accounting.domain.model.commands.ChangeLedgerAccountStatusCommand;
import com.brasper.platform.accounting.domain.model.commands.CreateLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.commands.JournalLineData;
import com.brasper.platform.accounting.domain.model.commands.RegisterJournalEntryCommand;
import com.brasper.platform.accounting.domain.model.commands.RenameLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.commands.ReverseJournalEntryCommand;
import com.brasper.platform.accounting.domain.model.valueobjects.AccountCode;
import com.brasper.platform.accounting.domain.model.valueobjects.EntrySource;
import com.brasper.platform.accounting.domain.repositories.JournalEntryRepository;
import com.brasper.platform.accounting.domain.repositories.LedgerAccountRepository;
import com.brasper.platform.shared.application.result.Result;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerCommandService {

    private final LedgerAccountRepository accounts;
    private final JournalEntryRepository entries;

    public LedgerCommandService(LedgerAccountRepository accounts, JournalEntryRepository entries) {
        this.accounts = accounts;
        this.entries = entries;
    }

    @Transactional
    public Result<LedgerAccount, LedgerCommandFailure> handle(CreateLedgerAccountCommand command) {
        if (accounts.existsByCode(command.code())) {
            return Result.failure(LedgerCommandFailure.DUPLICATE_ACCOUNT_CODE);
        }
        return Result.success(accounts.save(new LedgerAccount(command)));
    }

    @Transactional
    public Result<LedgerAccount, LedgerCommandFailure> handle(RenameLedgerAccountCommand command) {
        LedgerAccount account = accounts.findById(command.ledgerAccountId()).orElse(null);
        if (account == null) {
            return Result.failure(LedgerCommandFailure.ACCOUNT_NOT_FOUND);
        }
        account.rename(command);
        return Result.success(accounts.save(account));
    }

    /** Deactivates (never a system account) or reactivates; asking for the state it already has is a 409. */
    @Transactional
    public Result<LedgerAccount, LedgerCommandFailure> handle(ChangeLedgerAccountStatusCommand command) {
        LedgerAccount account = accounts.findById(command.ledgerAccountId()).orElse(null);
        if (account == null) {
            return Result.failure(LedgerCommandFailure.ACCOUNT_NOT_FOUND);
        }
        if (command.active() == account.isActive()) {
            return Result.failure(command.active()
                    ? LedgerCommandFailure.ACCOUNT_ALREADY_ACTIVE : LedgerCommandFailure.ACCOUNT_ALREADY_INACTIVE);
        }
        if (command.active()) {
            account.reactivate();
        } else if (account.isSystem()) {
            return Result.failure(LedgerCommandFailure.ACCOUNT_PROTECTED);
        } else {
            account.deactivate();
        }
        return Result.success(accounts.save(account));
    }

    /** The aggregate enforces the double-entry rules; any violation is reported as an invalid entry. */
    @Transactional
    public Result<JournalEntry, LedgerCommandFailure> handle(RegisterJournalEntryCommand command) {
        JournalEntry entry;
        try {
            entry = new JournalEntry(command);
        } catch (IllegalArgumentException invalid) {
            return Result.failure(LedgerCommandFailure.INVALID_ENTRY);
        }
        if (command.sourceId() != null && entries.existsBySourceAndSourceId(command.source(), command.sourceId())) {
            return Result.failure(LedgerCommandFailure.DUPLICATE_SOURCE);
        }
        return accountFailure(command.lines())
                .<Result<JournalEntry, LedgerCommandFailure>>map(Result::failure)
                .orElseGet(() -> Result.success(entries.save(entry)));
    }

    @Transactional
    public Result<JournalEntry, LedgerCommandFailure> handle(ReverseJournalEntryCommand command) {
        JournalEntry entry = entries.findById(command.journalEntryId()).orElse(null);
        if (entry == null) {
            return Result.failure(LedgerCommandFailure.ENTRY_NOT_FOUND);
        }
        if (entry.isReversed() || entry.getSource() == EntrySource.REVERSAL) {
            return Result.failure(LedgerCommandFailure.ALREADY_REVERSED);
        }
        JournalEntry reversal = entry.reverse(command.reversedOn());
        entries.save(entry);
        return Result.success(entries.save(reversal));
    }

    private Optional<LedgerCommandFailure> accountFailure(List<JournalLineData> lines) {
        Set<AccountCode> codes = lines.stream().map(JournalLineData::accountCode).collect(Collectors.toSet());
        Map<AccountCode, LedgerAccount> found = accounts.findAllByCodeIn(codes).stream()
                .collect(Collectors.toMap(LedgerAccount::getCode, Function.identity()));
        if (!found.keySet().containsAll(codes)) {
            return Optional.of(LedgerCommandFailure.ACCOUNT_NOT_FOUND);
        }
        return found.values().stream().allMatch(LedgerAccount::isActive)
                ? Optional.empty() : Optional.of(LedgerCommandFailure.ACCOUNT_INACTIVE);
    }
}
