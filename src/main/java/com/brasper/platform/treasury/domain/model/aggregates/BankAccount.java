package com.brasper.platform.treasury.domain.model.aggregates;

import com.brasper.platform.shared.domain.model.valueobjects.Currency;
import com.brasper.platform.shared.domain.model.valueobjects.Money;
import com.brasper.platform.treasury.domain.model.commands.OpenBankAccountCommand;
import com.brasper.platform.treasury.domain.model.commands.RegisterCashMovementCommand;
import com.brasper.platform.treasury.domain.model.commands.UpdateBankAccountCommand;
import com.brasper.platform.treasury.domain.model.entities.CashMovement;
import com.brasper.platform.treasury.domain.model.valueobjects.AccountNumber;
import com.brasper.platform.treasury.domain.model.valueobjects.AccountType;
import com.brasper.platform.treasury.domain.model.valueobjects.Bank;
import com.brasper.platform.treasury.domain.model.valueobjects.MovementDirection;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "bank_accounts", uniqueConstraints = @UniqueConstraint(
        name = BankAccount.ACCOUNT_NUMBER_UNIQUE_CONSTRAINT, columnNames = "account_number"))
public class BankAccount {

    public static final String ACCOUNT_NUMBER_UNIQUE_CONSTRAINT = "uk_bank_accounts_account_number";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Bank bank;

    @Column(name = "account_number", nullable = false, length = 50)
    private AccountNumber accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 3, updatable = false)
    private Currency currency;

    @Column(name = "opening_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal openingBalance;

    @Column(name = "opened_on", nullable = false)
    private LocalDate openedOn;

    @OneToMany(mappedBy = "bankAccount", cascade = CascadeType.ALL)
    private List<CashMovement> movements = new ArrayList<>();

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected BankAccount() {
    }

    public BankAccount(OpenBankAccountCommand command) {
        this.bank = Objects.requireNonNull(command.bank(), "bank");
        this.accountNumber = Objects.requireNonNull(command.accountNumber(), "accountNumber");
        this.type = Objects.requireNonNull(command.type(), "type");
        this.currency = Objects.requireNonNull(command.currency(), "currency");
        this.openingBalance = requireOpeningBalance(command.openingBalance());
        this.openedOn = Objects.requireNonNull(command.openedOn(), "openedOn");
    }

    /**
     * Corrects a typo in how the account was opened. Bank and number can always change; type, opening balance and
     * opening date only while the account has no movements, because balances and reports already rest on them.
     */
    public void update(UpdateBankAccountCommand command) {
        Bank newBank = Objects.requireNonNull(command.bank(), "bank");
        AccountNumber newNumber = Objects.requireNonNull(command.accountNumber(), "accountNumber");
        AccountType newType = Objects.requireNonNull(command.type(), "type");
        BigDecimal newBalance = requireOpeningBalance(command.openingBalance());
        LocalDate newOpenedOn = Objects.requireNonNull(command.openedOn(), "openedOn");
        if (hasMovements() && changesOpening(command)) {
            throw new IllegalStateException("An account with movements keeps its type, opening balance and date");
        }
        this.bank = newBank;
        this.accountNumber = newNumber;
        this.type = newType;
        this.openingBalance = newBalance;
        this.openedOn = newOpenedOn;
    }

    /** Whether the command changes the type, the opening balance or the opening date. */
    public boolean changesOpening(UpdateBankAccountCommand command) {
        return command.type() != type
                || command.openingBalance().amount().compareTo(openingBalance) != 0
                || !command.openedOn().equals(openedOn);
    }

    public boolean hasMovements() {
        return !movements.isEmpty();
    }

    private BigDecimal requireOpeningBalance(Money balance) {
        Objects.requireNonNull(balance, "openingBalance");
        if (balance.currency() != currency) {
            throw new IllegalArgumentException("Opening balance currency must match account currency");
        }
        if (balance.amount().precision() > 14) {
            throw new IllegalArgumentException("Opening balance exceeds numeric(14,2)");
        }
        return balance.amount();
    }

    public CashMovement registerMovement(RegisterCashMovementCommand command) {
        if (!active) {
            throw new IllegalStateException("Bank account " + id + " is inactive");
        }
        if (!Objects.equals(id, command.bankAccountId())) {
            throw new IllegalArgumentException("Movement must belong to this account");
        }
        CashMovement movement = new CashMovement(this, command);
        movements.add(movement);
        updatedAt = Instant.now();
        return movement;
    }

    // shortcut: balance loads the lazy history in a transaction, use SQL sums when histories grow.
    public Money currentBalance() {
        Money balance = getOpeningBalance();
        for (CashMovement movement : movements) {
            balance = movement.getDirection() == MovementDirection.INFLOW
                    ? balance.add(movement.getAmount()) : balance.subtract(movement.getAmount());
        }
        return balance;
    }

    public List<CashMovement> getMovements() {
        return List.copyOf(movements);
    }

    /** Only an account with a zero balance stops taking movements; its history stays. */
    public void deactivate() {
        if (!active) {
            throw new IllegalStateException("Already inactive");
        }
        if (currentBalance().amount().signum() != 0) {
            throw new IllegalStateException("Only an account with a zero balance can be deactivated");
        }
        active = false;
    }

    public void reactivate() {
        if (active) {
            throw new IllegalStateException("Already active");
        }
        active = true;
    }

    public boolean isActive() {
        return active;
    }

    @PrePersist
    void onCreate() {
        createdAt = updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Bank getBank() {
        return bank;
    }

    public AccountNumber getAccountNumber() {
        return accountNumber;
    }

    public AccountType getType() {
        return type;
    }

    public Currency getCurrency() {
        return currency;
    }

    public Money getOpeningBalance() {
        return new Money(openingBalance, currency);
    }

    public LocalDate getOpenedOn() {
        return openedOn;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
