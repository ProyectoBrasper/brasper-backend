package com.brasper.platform.expenses.application.queryservices;

import com.brasper.platform.expenses.domain.model.aggregates.Supplier;
import com.brasper.platform.expenses.domain.repositories.SupplierRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SupplierQueryService {

    private final SupplierRepository suppliers;

    public SupplierQueryService(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    public List<Supplier> findAll() {
        return suppliers.findAll();
    }

    /** All of them, or only the active ({@code true}) or inactive ({@code false}) ones. Short lists: filtered in memory. */
    public List<Supplier> findAll(Boolean active) {
        return active == null ? findAll() : findAll().stream().filter(item -> item.isActive() == active).toList();
    }

    public Optional<Supplier> findById(Long id) {
        return suppliers.findById(id);
    }
}
