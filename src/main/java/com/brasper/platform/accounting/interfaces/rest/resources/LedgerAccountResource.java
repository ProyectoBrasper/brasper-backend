package com.brasper.platform.accounting.interfaces.rest.resources;
import com.brasper.platform.accounting.domain.model.valueobjects.LedgerAccountType;

/** {@code system}: a seeded account the automatic entries use; it cannot be deactivated. */
public record LedgerAccountResource(Long id, String code, String name, LedgerAccountType type, boolean active, boolean system) { }
