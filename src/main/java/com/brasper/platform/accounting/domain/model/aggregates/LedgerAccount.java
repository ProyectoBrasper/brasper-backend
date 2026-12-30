package com.brasper.platform.accounting.domain.model.aggregates;

import com.brasper.platform.accounting.domain.model.commands.CreateLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.commands.RenameLedgerAccountCommand;
import com.brasper.platform.accounting.domain.model.valueobjects.AccountCode;
import com.brasper.platform.accounting.domain.model.valueobjects.LedgerAccountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Entity
@Table(name = "ledger_accounts", uniqueConstraints = @UniqueConstraint(
        name = LedgerAccount.CODE_UNIQUE_CONSTRAINT, columnNames = "code"))
public class LedgerAccount {
    public static final String CODE_UNIQUE_CONSTRAINT = "uk_ledger_accounts_code";
    /** The seeded accounts: the automatic entries, depreciation and tax returns post to them, so they never go inactive. */
    public static final Set<AccountCode> SYSTEM_CODES = Stream.of("10", "12", "16", "33", "39", "40111", "4017", "42",
            "45", "455", "50", "59", "60", "62", "63", "65", "67", "68", "70", "77", "122")
            .map(AccountCode::new).collect(Collectors.toUnmodifiableSet());

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 10, updatable = false) private AccountCode code;
    @Column(nullable = false, length = 200) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LedgerAccountType type;
    @Column(nullable = false) private boolean active;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected LedgerAccount() { }
    public LedgerAccount(CreateLedgerAccountCommand command) {
        code = Objects.requireNonNull(command.code(), "code");
        name = requireName(command.name());
        type = Objects.requireNonNull(command.type(), "type");
        active = true;
    }
    /** A deactivated account keeps its history and balance but takes no new entries; system accounts stay active. */
    public void deactivate() {
        if (isSystem()) throw new IllegalStateException("System account " + code.value() + " cannot be deactivated");
        if (!active) throw new IllegalStateException("Already inactive");
        active = false;
    }
    public void reactivate() {
        if (active) throw new IllegalStateException("Already active");
        active = true;
    }
    public boolean isSystem() { return SYSTEM_CODES.contains(code); }
    /** Only the name: the code and type drive the automatic entries and the reports. */
    public void rename(RenameLedgerAccountCommand command) { name = requireName(command.name()); }
    private static String requireName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 200) {
            throw new IllegalArgumentException("Name is required and must not exceed 200 characters");
        }
        return name.strip();
    }
    public Long getId() { return id; }
    public AccountCode getCode() { return code; }
    public String getName() { return name; }
    public LedgerAccountType getType() { return type; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    @PrePersist
    void onCreate() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }
}
