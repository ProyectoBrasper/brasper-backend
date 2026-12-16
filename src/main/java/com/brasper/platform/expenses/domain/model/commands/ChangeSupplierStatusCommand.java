package com.brasper.platform.expenses.domain.model.commands;

/** Deactivates ({@code active = false}) or reactivates a supplier. */
public record ChangeSupplierStatusCommand(Long supplierId, boolean active) {
}
