package com.brasper.platform.expenses.domain.model.commands;

import com.brasper.platform.expenses.domain.model.valueobjects.SupplierType;
import com.brasper.platform.shared.domain.model.valueobjects.Ruc;

/**
 * A null RUC or type keeps the current one (clients that do not send them). A company still needs a RUC. Expenses point
 * to the supplier by id, so they show the corrected RUC too.
 */
public record UpdateSupplierCommand(Long supplierId, String businessName, String phone, Ruc ruc, SupplierType type) {
    public UpdateSupplierCommand(Long supplierId, String businessName, String phone) {
        this(supplierId, businessName, phone, null, null);
    }
}
