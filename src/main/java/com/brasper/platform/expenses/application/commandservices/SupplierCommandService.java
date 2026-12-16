package com.brasper.platform.expenses.application.commandservices;

import com.brasper.platform.expenses.domain.model.aggregates.Supplier;
import com.brasper.platform.expenses.domain.model.commands.ChangeSupplierStatusCommand;
import com.brasper.platform.expenses.domain.model.commands.CreateSupplierCommand;
import com.brasper.platform.expenses.domain.model.commands.UpdateSupplierCommand;
import com.brasper.platform.expenses.domain.model.valueobjects.SupplierType;
import com.brasper.platform.expenses.domain.repositories.SupplierRepository;
import com.brasper.platform.shared.application.result.Result;
import com.brasper.platform.shared.domain.model.valueobjects.Ruc;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierCommandService {

    private final SupplierRepository suppliers;

    public SupplierCommandService(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    @Transactional
    public Result<Supplier, SupplierCommandFailure> handle(CreateSupplierCommand command) {
        if (command.type() == SupplierType.COMPANY && command.ruc() == null) {
            return Result.failure(SupplierCommandFailure.RUC_REQUIRED_FOR_COMPANY);
        }
        if (command.ruc() != null && suppliers.existsByRuc(command.ruc())) {
            return Result.failure(SupplierCommandFailure.DUPLICATE_RUC);
        }
        return Result.success(suppliers.save(new Supplier(command)));
    }

    @Transactional
    public Result<Supplier, SupplierCommandFailure> handle(UpdateSupplierCommand command) {
        Supplier supplier = suppliers.findById(command.supplierId()).orElse(null);
        if (supplier == null) {
            return Result.failure(SupplierCommandFailure.SUPPLIER_NOT_FOUND);
        }
        SupplierType type = command.type() != null ? command.type() : supplier.getType();
        Ruc ruc = command.ruc() != null ? command.ruc() : supplier.getRuc();
        if (type == SupplierType.COMPANY && ruc == null) {
            return Result.failure(SupplierCommandFailure.RUC_REQUIRED_FOR_COMPANY);
        }
        if (command.ruc() != null && !command.ruc().equals(supplier.getRuc()) && suppliers.existsByRuc(command.ruc())) {
            return Result.failure(SupplierCommandFailure.DUPLICATE_RUC);
        }
        supplier.update(command);
        return Result.success(suppliers.save(supplier));
    }

    /** Deactivates or reactivates; asking for the state it already has is a 409. */
    @Transactional
    public Result<Supplier, SupplierCommandFailure> handle(ChangeSupplierStatusCommand command) {
        Supplier supplier = suppliers.findById(command.supplierId()).orElse(null);
        if (supplier == null) {
            return Result.failure(SupplierCommandFailure.SUPPLIER_NOT_FOUND);
        }
        if (command.active() == supplier.isActive()) {
            return Result.failure(command.active()
                    ? SupplierCommandFailure.SUPPLIER_ALREADY_ACTIVE : SupplierCommandFailure.SUPPLIER_ALREADY_INACTIVE);
        }
        if (command.active()) {
            supplier.reactivate();
        } else {
            supplier.deactivate();
        }
        return Result.success(suppliers.save(supplier));
    }
}
