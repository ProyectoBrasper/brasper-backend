package com.brasper.platform.treasury.application.commandservices;

import com.brasper.platform.shared.application.result.Result;
import com.brasper.platform.treasury.domain.model.aggregates.BankAccount;
import com.brasper.platform.treasury.domain.model.commands.ChangeBankAccountStatusCommand;
import com.brasper.platform.treasury.domain.model.commands.OpenBankAccountCommand;
import com.brasper.platform.treasury.domain.model.commands.RegisterCashMovementCommand;
import com.brasper.platform.treasury.domain.model.commands.TransferFundsCommand;
import com.brasper.platform.treasury.domain.model.commands.UpdateBankAccountCommand;
import com.brasper.platform.treasury.domain.model.valueobjects.MovementDirection;
import com.brasper.platform.treasury.domain.model.valueobjects.MovementSource;
import com.brasper.platform.treasury.domain.repositories.BankAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankAccountCommandService {

    private final BankAccountRepository accounts;

    public BankAccountCommandService(BankAccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public Result<BankAccount, BankAccountCommandFailure> handle(OpenBankAccountCommand command) {
        if (!command.currency().isSupported()) {
            return Result.failure(BankAccountCommandFailure.UNSUPPORTED_CURRENCY);
        }
        if (accounts.existsByAccountNumber(command.accountNumber())) {
            return Result.failure(BankAccountCommandFailure.DUPLICATE_ACCOUNT_NUMBER);
        }
        return Result.success(accounts.save(new BankAccount(command)));
    }

    @Transactional
    public Result<BankAccount, BankAccountCommandFailure> handle(UpdateBankAccountCommand command) {
        BankAccount account = accounts.findById(command.bankAccountId()).orElse(null);
        if (account == null) {
            return Result.failure(BankAccountCommandFailure.BANK_ACCOUNT_NOT_FOUND);
        }
        if (command.openingBalance().currency() != account.getCurrency()) {
            return Result.failure(BankAccountCommandFailure.CURRENCY_MISMATCH);
        }
        boolean numberTaken = accounts.findByAccountNumber(command.accountNumber())
                .filter(other -> !other.getId().equals(account.getId()))
                .isPresent();
        if (numberTaken) {
            return Result.failure(BankAccountCommandFailure.DUPLICATE_ACCOUNT_NUMBER);
        }
        if (account.hasMovements() && account.changesOpening(command)) {
            return Result.failure(BankAccountCommandFailure.ACCOUNT_HAS_MOVEMENTS);
        }
        account.update(command);
        return Result.success(accounts.save(account));
    }

    @Transactional
    public Result<BankAccount, BankAccountCommandFailure> handle(RegisterCashMovementCommand command) {
        BankAccount account = accounts.findById(command.bankAccountId()).orElse(null);
        if (account == null) {
            return Result.failure(BankAccountCommandFailure.BANK_ACCOUNT_NOT_FOUND);
        }
        if (!account.isActive()) {
            return Result.failure(BankAccountCommandFailure.ACCOUNT_INACTIVE);
        }
        if (command.amount().currency() != account.getCurrency()) {
            return Result.failure(BankAccountCommandFailure.CURRENCY_MISMATCH);
        }
        account.registerMovement(command);
        return Result.success(accounts.save(account));
    }

    /** Moves funds between two accounts; returns the origin account. The counterpart account id is the movements' sourceId. */
    @Transactional
    public Result<BankAccount, BankAccountCommandFailure> handle(TransferFundsCommand command) {
        if (command.fromAccountId().equals(command.toAccountId())) {
            return Result.failure(BankAccountCommandFailure.SAME_ACCOUNT);
        }
        BankAccount from = accounts.findById(command.fromAccountId()).orElse(null);
        BankAccount to = accounts.findById(command.toAccountId()).orElse(null);
        if (from == null || to == null) {
            return Result.failure(BankAccountCommandFailure.BANK_ACCOUNT_NOT_FOUND);
        }
        if (!from.isActive() || !to.isActive()) {
            return Result.failure(BankAccountCommandFailure.ACCOUNT_INACTIVE);
        }
        if (command.amount().currency() != from.getCurrency() || from.getCurrency() != to.getCurrency()) {
            return Result.failure(BankAccountCommandFailure.CURRENCY_MISMATCH);
        }
        from.registerMovement(movement(from, to, MovementDirection.OUTFLOW, command));
        to.registerMovement(movement(to, from, MovementDirection.INFLOW, command));
        accounts.save(to);
        return Result.success(accounts.save(from));
    }

    private static RegisterCashMovementCommand movement(BankAccount account, BankAccount counterpart,
            MovementDirection direction, TransferFundsCommand command) {
        return new RegisterCashMovementCommand(account.getId(), command.transferredOn(), direction,
                command.amount(), command.concept(), MovementSource.TRANSFER, counterpart.getId());
    }

    /** Deactivates (only with a zero balance) or reactivates; asking for the state it already has is a 409. */
    @Transactional
    public Result<BankAccount, BankAccountCommandFailure> handle(ChangeBankAccountStatusCommand command) {
        BankAccount account = accounts.findById(command.bankAccountId()).orElse(null);
        if (account == null) {
            return Result.failure(BankAccountCommandFailure.BANK_ACCOUNT_NOT_FOUND);
        }
        if (command.active() == account.isActive()) {
            return Result.failure(command.active()
                    ? BankAccountCommandFailure.ACCOUNT_ALREADY_ACTIVE : BankAccountCommandFailure.ACCOUNT_ALREADY_INACTIVE);
        }
        if (command.active()) {
            account.reactivate();
        } else if (account.currentBalance().amount().signum() != 0) {
            return Result.failure(BankAccountCommandFailure.BALANCE_NOT_ZERO);
        } else {
            account.deactivate();
        }
        return Result.success(accounts.save(account));
    }
}
