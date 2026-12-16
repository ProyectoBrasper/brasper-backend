package com.brasper.platform.treasury.domain.model.commands;

import com.brasper.platform.shared.domain.model.valueobjects.Money;
import com.brasper.platform.treasury.domain.model.valueobjects.AccountNumber;
import com.brasper.platform.treasury.domain.model.valueobjects.AccountType;
import com.brasper.platform.treasury.domain.model.valueobjects.Bank;
import java.time.LocalDate;

/** Corrects how an account was opened; the currency never changes. */
public record UpdateBankAccountCommand(Long bankAccountId, Bank bank, AccountNumber accountNumber, AccountType type,
                                       Money openingBalance, LocalDate openedOn) {
}
